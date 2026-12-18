package org.dromara.common.oss.client;

import cn.hutool.core.lang.Assert;
import cn.hutool.core.util.IdUtil;
import org.dromara.common.core.utils.DateUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.oss.config.OssClientConfig;
import org.dromara.common.oss.exception.S3StorageException;
import org.dromara.common.oss.io.OutputStreamDownloadSubscriber;
import org.dromara.common.oss.model.*;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.async.AsyncRequestBody;
import software.amazon.awssdk.core.async.AsyncResponseTransformer;
import software.amazon.awssdk.core.async.ResponsePublisher;
import software.amazon.awssdk.http.SdkHttpFullRequest;
import software.amazon.awssdk.http.SdkHttpMethod;
import software.amazon.awssdk.http.auth.aws.signer.AwsV4FamilyHttpSigner;
import software.amazon.awssdk.http.auth.aws.signer.AwsV4HttpSigner;
import software.amazon.awssdk.http.auth.spi.signer.HttpSigner;
import software.amazon.awssdk.http.auth.spi.signer.SignRequest;
import software.amazon.awssdk.identity.spi.AwsCredentialsIdentity;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3AsyncClient;
import software.amazon.awssdk.services.s3.model.*;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.transfer.s3.S3TransferManager;
import software.amazon.awssdk.transfer.s3.model.CompletedUpload;
import software.amazon.awssdk.transfer.s3.model.DownloadRequest;
import software.amazon.awssdk.transfer.s3.progress.TransferListener;
import software.amazon.awssdk.utils.http.SdkHttpUtils;

import java.io.*;
import java.net.URI;
import java.nio.channels.Channels;
import java.nio.channels.ReadableByteChannel;
import java.nio.channels.SeekableByteChannel;
import java.nio.channels.WritableByteChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.*;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * 抽象S3存储客户端实现类。
 *
 * @author 秋辞未寒
 */
public abstract class AbstractOssClientImpl implements OssClient {

    private final AtomicBoolean initialized = new AtomicBoolean(false);

    /**
     * S3 存储客户端ID
     * <p>
     * 用于标识客户端，初始化后不允许更改
     */
    protected final String clientId;

    /**
     * S3 存储客户端配置。
     */
    protected OssClientConfig config;

    /**
     * Amazon S3 异步客户端。
     */
    protected S3AsyncClient s3AsyncClient;

    /**
     * 用于管理 S3 数据传输的高级工具。
     */
    protected S3TransferManager s3TransferManager;

    /**
     * AWS S3 预签名 URL 生成器。
     */
    protected S3Presigner s3Presigner;

    /**
     * 异步调度线程池。
     */
    protected ExecutorService asyncExecutor;

    /**
     * 构造 S3 存储客户端基础实现。
     *
     * @param clientId 客户端 ID
     * @param config   S3 存储客户端配置
     */
    public AbstractOssClientImpl(String clientId, OssClientConfig config) {
        Assert.notNull(config, () -> S3StorageException.form("S3StorageClientConfig must not be null"));
        // 如果没有设置存储客户端ID，则随机生成一个
        this.clientId = StringUtils.isBlank(clientId) ? IdUtil.fastSimpleUUID() : clientId;
        this.config = config;
        this.initialize();
    }

    /**
     * 获取客户端 ID。
     *
     * @return 客户端 ID
     */
    @Override
    public String clientId() {
        return this.clientId;
    }

    /**
     * 获取客户端配置副本。
     *
     * @return 客户端配置副本
     */
    @Override
    public OssClientConfig config() {
        // 仅返回copy副本，防篡改
        return this.config.copy();
    }

    /**
     * 判断客户端是否已经初始化。
     *
     * @return 是否已初始化
     */
    @Override
    public boolean isInitialized() {
        return initialized.get();
    }

    /**
     * 初始化底层 S3 客户端资源。
     */
    @Override
    public void initialize() {
        // 如果已经是初始化状态，则直接返回
        if (isInitialized()) {
            return;
        }
        try {
            doInitialize();
            // 将状态转为已初始化
            initialized.compareAndSet(false, true);
        } catch (Exception e) {
            throw toStorageException(e);
        }
    }

    /**
     * 执行客户端具体初始化逻辑。
     */
    abstract void doInitialize();

    /**
     * 使用回调校验当前客户端配置。
     *
     * @param verifyConfigAction 配置校验回调
     * @return 是否校验通过
     */
    @Override
    public boolean verifyConfig(Function<OssClientConfig, Boolean> verifyConfigAction) {
        OssClientConfig config = config();
        return Boolean.TRUE.equals(verifyConfigAction.apply(config));
    }

    /**
     * 校验当前客户端配置是否与指定配置一致。
     *
     * @param verifyConfig 待校验配置
     * @return 是否一致
     */
    @Override
    public boolean verifyConfig(OssClientConfig verifyConfig) {
        return verifyConfig((config) -> Objects.equals(config, verifyConfig));
    }

    /**
     * 根据文件名构建对象键。
     *
     * @param fileName 原始文件名
     * @return 对象键
     */
    @Override
    public String buildPathKey(String fileName) {
        return buildPathKey(null, fileName);
    }

    /**
     * 根据业务前缀和文件名构建对象键。
     *
     * @param businessPrefix 业务前缀
     * @param fileName       原始文件名
     * @return 对象键
     */
    @Override
    public String buildPathKey(String businessPrefix, String fileName) {
        String defaultPrefix = config.prefix()
            .orElse("");
        String mergedPrefix = mergePrefix(defaultPrefix, businessPrefix);
        String suffix = suffix(fileName);
        String datePath = DateUtils.format(new Date(), "yyyy/MM/dd");
        String uuid = IdUtil.fastSimpleUUID();
        String path = mergedPrefix.isEmpty() ? datePath + StringUtils.SLASH + uuid : mergedPrefix + StringUtils.SLASH + datePath + StringUtils.SLASH + uuid;
        return path + suffix;
    }

    /**
     * 执行自定义上传请求。
     *
     * @param body                            上传请求体
     * @param putObjectRequestBuilderConsumer PutObject 请求构建回调
     * @param transferListeners               传输监听器集合
     * @param handleAsyncAction               上传完成处理函数
     * @param <T>                             返回值类型
     * @return 上传处理结果
     */
    @Override
    public <T> T doCustomUpload(AsyncRequestBody body, Consumer<PutObjectRequest.Builder> putObjectRequestBuilderConsumer, Collection<TransferListener> transferListeners, BiFunction<CompletedUpload, Throwable, T> handleAsyncAction) {
        try {
            return s3TransferManager.upload(uploadRequestBuilder -> {
                    uploadRequestBuilder.requestBody(body)
                        .putObjectRequest(putObjectRequestBuilderConsumer)
                        .transferListeners(transferListeners);
                })
                .completionFuture()
                .handleAsync(handleAsyncAction)
                .join();
        } catch (Exception e) {
            throw toStorageException(e);
        }
    }

    /**
     * 执行自定义上传请求。
     *
     * @param body                            上传请求体
     * @param putObjectRequestBuilderConsumer PutObject 请求构建回调
     * @param handleAsyncAction               上传完成处理函数
     * @param <T>                             返回值类型
     * @return 上传处理结果
     */
    @Override
    public <T> T doCustomUpload(AsyncRequestBody body, Consumer<PutObjectRequest.Builder> putObjectRequestBuilderConsumer, BiFunction<CompletedUpload, Throwable, T> handleAsyncAction) {
        return doCustomUpload(body, putObjectRequestBuilderConsumer, null, handleAsyncAction);
    }

    /**
     * 执行自定义上传请求并返回统一异步结果。
     *
     * @param body                            上传请求体
     * @param putObjectRequestBuilderConsumer PutObject 请求构建回调
     * @param transferListeners               传输监听器集合
     * @return 上传结果
     */
    @Override
    public HandleAsyncResult<PutObjectResponse> doCustomUpload(AsyncRequestBody body, Consumer<PutObjectRequest.Builder> putObjectRequestBuilderConsumer, Collection<TransferListener> transferListeners) {
        return doCustomUpload(body, putObjectRequestBuilderConsumer, transferListeners, (completedUpload, throwable) -> {
            if (completedUpload == null) {
                return HandleAsyncResult.of(null, throwable);
            }
            return HandleAsyncResult.of(completedUpload.response(), throwable);
        });
    }

    /**
     * 执行自定义上传请求并返回统一异步结果。
     *
     * @param body                            上传请求体
     * @param putObjectRequestBuilderConsumer PutObject 请求构建回调
     * @return 上传结果
     */
    @Override
    public HandleAsyncResult<PutObjectResponse> doCustomUpload(AsyncRequestBody body, Consumer<PutObjectRequest.Builder> putObjectRequestBuilderConsumer) {
        return doCustomUpload(body, putObjectRequestBuilderConsumer, null, (completedUpload, throwable) -> {
            if (completedUpload == null) {
                return HandleAsyncResult.of(null, throwable);
            }
            return HandleAsyncResult.of(completedUpload.response(), throwable);
        });
    }

    /**
     * 上传本地路径文件到指定存储桶。
     *
     * @param bucket  存储桶名称
     * @param key     对象键
     * @param path    文件路径
     * @param options 上传选项
     * @return 上传结果
     */
    @Override
    public PutObjectResult bucketUpload(String bucket, String key, Path path, Options options) {
        AsyncRequestBody body = AsyncRequestBody.fromFile(path);
        return bucketUpload(bucket, key, body, options);
    }

    /**
     * 上传本地路径文件到指定存储桶。
     *
     * @param bucket 存储桶名称
     * @param key    对象键
     * @param path   文件路径
     * @return 上传结果
     */
    @Override
    public PutObjectResult bucketUpload(String bucket, String key, Path path) {
        return bucketUpload(bucket, key, path, Options.builder());
    }

    /**
     * 上传文件到指定存储桶。
     *
     * @param bucket  存储桶名称
     * @param key     对象键
     * @param file    文件对象
     * @param options 上传选项
     * @return 上传结果
     */
    @Override
    public PutObjectResult bucketUpload(String bucket, String key, File file, Options options) {
        AsyncRequestBody body = AsyncRequestBody.fromFile(file);
        return bucketUpload(bucket, key, body, options);
    }

    /**
     * 上传文件到指定存储桶。
     *
     * @param bucket 存储桶名称
     * @param key    对象键
     * @param file   文件对象
     * @return 上传结果
     */
    @Override
    public PutObjectResult bucketUpload(String bucket, String key, File file) {
        return bucketUpload(bucket, key, file, Options.builder());
    }

    /**
     * 上传随机访问文件到指定存储桶。
     *
     * @param bucket  存储桶名称
     * @param key     对象键
     * @param file    随机访问文件
     * @param options 上传选项
     * @return 上传结果
     */
    @Override
    public PutObjectResult bucketUpload(String bucket, String key, RandomAccessFile file, Options options) {
        try {
            // 以文件的大小为准
            options.setLength(file.length());
            return bucketUpload(bucket, key, file.getChannel(), -1L, options);
        } catch (Exception e) {
            throw toStorageException(e);
        }
    }

    /**
     * 上传随机访问文件到指定存储桶。
     *
     * @param bucket 存储桶名称
     * @param key    对象键
     * @param file   随机访问文件
     * @return 上传结果
     */
    @Override
    public PutObjectResult bucketUpload(String bucket, String key, RandomAccessFile file) {
        return bucketUpload(bucket, key, file, Options.builder());
    }

    /**
     * 上传可读通道数据到指定存储桶。
     *
     * @param bucket        存储桶名称
     * @param key           对象键
     * @param channel       可读通道
     * @param contentLength 内容长度
     * @param options       上传选项
     * @return 上传结果
     */
    @Override
    public PutObjectResult bucketUpload(String bucket, String key, ReadableByteChannel channel, long contentLength, Options options) {
        // 让调用者自行处理通道的关闭
        InputStream in = Channels.newInputStream(channel);
        try {
            // 如果可以实时获取文件大小，则优先是有实时获取的
            long size = contentLength;
            if (channel instanceof SeekableByteChannel byteChannel) {
                size = byteChannel.size();
            }
            return bucketUpload(bucket, key, in, size, options);
        } catch (Exception e) {
            throw toStorageException(e);
        }
    }

    /**
     * 上传可读通道数据到指定存储桶。
     *
     * @param bucket        存储桶名称
     * @param key           对象键
     * @param channel       可读通道
     * @param contentLength 内容长度
     * @return 上传结果
     */
    @Override
    public PutObjectResult bucketUpload(String bucket, String key, ReadableByteChannel channel, long contentLength) {
        return bucketUpload(bucket, key, channel, contentLength, Options.builder());
    }

    /**
     * 上传输入流数据到指定存储桶。
     *
     * @param bucket        存储桶名称
     * @param key           对象键
     * @param in            输入流
     * @param contentLength 内容长度
     * @param options       上传选项
     * @return 上传结果
     */
    @Override
    public PutObjectResult bucketUpload(String bucket, String key, InputStream in, long contentLength, Options options) {
        Path tempFile = null;
        try {
            tempFile = Files.createTempFile("ruoyi-oss-upload-", ".tmp");
            try (OutputStream out = Files.newOutputStream(tempFile)) {
                in.transferTo(out);
            }
            options.setLength(Files.size(tempFile));
            return bucketUpload(bucket, key, tempFile, options);
        } catch (Exception e) {
            throw toStorageException(e);
        } finally {
            if (tempFile != null) {
                try {
                    Files.deleteIfExists(tempFile);
                } catch (IOException ignored) {
                    // 临时文件清理失败不影响上传结果。
                }
            }
        }
    }

    /**
     * 上传输入流数据到指定存储桶。
     *
     * @param bucket        存储桶名称
     * @param key           对象键
     * @param in            输入流
     * @param contentLength 内容长度
     * @return 上传结果
     */
    @Override
    public PutObjectResult bucketUpload(String bucket, String key, InputStream in, long contentLength) {
        return bucketUpload(bucket, key, in, contentLength, Options.builder());
    }

    /**
     * 上传字节数组到指定存储桶。
     *
     * @param bucket  存储桶名称
     * @param key     对象键
     * @param data    字节数组
     * @param options 上传选项
     * @return 上传结果
     */
    @Override
    public PutObjectResult bucketUpload(String bucket, String key, byte[] data, Options options) {
        options.setLength((long) data.length);
        AsyncRequestBody body = AsyncRequestBody.fromBytes(data);
        return bucketUpload(bucket, key, body, options);
    }

    /**
     * 上传字节数组到指定存储桶。
     *
     * @param bucket 存储桶名称
     * @param key    对象键
     * @param data   字节数组
     * @return 上传结果
     */
    @Override
    public PutObjectResult bucketUpload(String bucket, String key, byte[] data) {
        return bucketUpload(bucket, key, data, Options.builder());
    }

    /**
     * 执行指定存储桶的底层上传。
     *
     * @param bucket  存储桶名称
     * @param key     对象键
     * @param body    上传请求体
     * @param options 上传选项
     * @return 上传结果
     */
    private PutObjectResult bucketUpload(String bucket, String key, AsyncRequestBody body, Options options) {
        // 优先使用body中的内容大小，如果不存在，再获取可选项中的
        Long contentLength = body.contentLength().orElse(options.getLength());
        // 优先使用body中的内容类型，如果不存在，再获取可选项中的
        String contentType = StringUtils.isBlank(options.getContentType()) ? body.contentType() : options.getContentType();
        String md5Digest = options.getMd5Digest();
        Map<String, String> metadata = options.getMetadata();
        Collection<TransferListener> transferListeners = options.getTransferListeners();
        HandleAsyncResult<PutObjectResponse> result = doCustomUpload(body, builder -> {
            builder.bucket(bucket)
                .key(key)
                .contentMD5(md5Digest)
                .contentType(contentType)
                .contentLength(contentLength)
                .metadata(metadata);
        }, transferListeners);
        if (result.isFailure()) {
            throw toStorageException(result.error());
        }
        Optional<PutObjectResponse> opt = result.getResult();
        if (opt.isEmpty()) {
            throw S3StorageException.form("response is empty.");
        }
        PutObjectResponse response = opt.get();
        // 不知道什么原因导致 response.size() 返回了一个 null size ，此处做一个适配...
        Long size = response.size();
        if (size == null) {
            size = contentLength == null ? 0 : contentLength;
        }
        return PutObjectResult.form(objectUrl(bucket, key), key, response.eTag(), size);
    }

    /**
     * 初始化指定桶的分片上传，对象内容类型和元数据在此阶段设置。
     */
    @Override
    public String bucketInitiateMultipartUpload(String bucket, String key, Options options) {
        try {
            CreateMultipartUploadResponse response = s3AsyncClient.createMultipartUpload(builder ->
                builder.bucket(bucket)
                    .key(key)
                    .contentType(options.getContentType())
                    .metadata(options.getMetadata())
            ).join();
            return response.uploadId();
        } catch (Exception e) {
            throw toStorageException(e);
        }
    }

    /**
     * 使用默认选项初始化指定桶的分片上传。
     */
    @Override
    public String bucketInitiateMultipartUpload(String bucket, String key) {
        return bucketInitiateMultipartUpload(bucket, key, Options.create());
    }

    /**
     * 上传单个分片，请求体的长度和流生命周期由调用方管理。
     */
    @Override
    public PartUploadResult bucketUploadPart(String bucket, String key, String uploadId, int partNumber, AsyncRequestBody body) {
        try {
            UploadPartResponse response = s3AsyncClient.uploadPart(builder ->
                builder.bucket(bucket)
                    .key(key)
                    .uploadId(uploadId)
                    .partNumber(partNumber), body
            ).join();
            return PartUploadResult.form(partNumber, response.eTag());
        } catch (Exception e) {
            throw toStorageException(e);
        }
    }

    /**
     * 生成指定桶的分片上传签名，保留绑定默认桶的自定义域名语义。
     */
    @Override
    public String bucketPresignUploadPartUrl(String bucket, String key, String uploadId, int partNumber, Duration expiredTime) {
        if (useBucketBoundDomain(bucket)) {
            return bucketBoundDomainPresignUrl(SdkHttpMethod.PUT, key, expiredTime, Collections.emptyMap(),
                Map.of("uploadId", uploadId, "partNumber", Integer.toString(partNumber)));
        }
        try {
            return s3Presigner.presignUploadPart(builder ->
                builder.signatureDuration(expiredTime)
                    .uploadPartRequest(request ->
                        request.bucket(bucket)
                            .key(key)
                            .uploadId(uploadId)
                            .partNumber(partNumber))
            ).url().toExternalForm();
        } catch (Exception e) {
            throw toStorageException(e);
        }
    }

    /**
     * 查询一页已上传分片，按编号升序返回编号和 ETag。
     */
    @Override
    public List<PartUploadResult> bucketListParts(String bucket, String key, String uploadId, Integer maxParts, Integer partNumberMarker) {
        try {
            ListPartsResponse response = s3AsyncClient.listParts(builder ->
                builder.bucket(bucket)
                    .key(key)
                    .uploadId(uploadId)
                    .maxParts(maxParts != null ? maxParts : 1000)
                    .partNumberMarker(partNumberMarker != null ? partNumberMarker : 0)
            ).join();
            return response.parts().stream()
                .sorted(Comparator.comparingInt(Part::partNumber))
                .map(part -> PartUploadResult.form(part.partNumber(), part.eTag()))
                .toList();
        } catch (Exception e) {
            throw toStorageException(e);
        }
    }

    /**
     * 按分片编号排序后提交合并，不修改调用方集合或剥离 ETag 引号。
     */
    @Override
    public PutObjectResult bucketCompleteMultipartUpload(String bucket, String key, String uploadId, Collection<PartUploadResult> parts) {
        try {
            Assert.notEmpty(parts, () -> S3StorageException.form("分片列表不能为空"));
            List<CompletedPart> sortedParts = parts.stream()
                .sorted(Comparator.comparingInt(PartUploadResult::partNumber))
                .map(part -> CompletedPart.builder().partNumber(part.partNumber()).eTag(part.eTag()).build())
                .toList();
            CompleteMultipartUploadResponse response = s3AsyncClient.completeMultipartUpload(builder ->
                    builder.bucket(bucket)
                        .key(key)
                        .uploadId(uploadId)
                        .multipartUpload(upload -> upload.parts(sortedParts)))
                .join();
            // 合并响应不包含文件大小，沿用普通上传未知大小返回 0 的约定。
            return PutObjectResult.form(objectUrl(bucket, key), key, response.eTag(), 0);
        } catch (Exception e) {
            throw toStorageException(e);
        }
    }

    /**
     * 取消指定桶的分片上传；调用方负责协调仍在执行的分片请求及后续清理。
     */
    @Override
    public void bucketAbortMultipartUpload(String bucket, String key, String uploadId) {
        try {
            s3AsyncClient.abortMultipartUpload(builder ->
                builder.bucket(bucket)
                    .key(key)
                    .uploadId(uploadId)
            ).join();
        } catch (Exception e) {
            throw toStorageException(e);
        }
    }

    /**
     * 初始化分片上传（默认存储桶）。
     */
    @Override
    public String initiateMultipartUpload(String key, Options options) {
        return bucketInitiateMultipartUpload(defaultBucket(), key, options);
    }

    /**
     * 使用默认选项初始化分片上传（默认存储桶）。
     */
    @Override
    public String initiateMultipartUpload(String key) {
        return bucketInitiateMultipartUpload(defaultBucket(), key);
    }

    /**
     * 上传单个分片（默认存储桶）。
     */
    @Override
    public PartUploadResult uploadPart(String key, String uploadId, int partNumber, AsyncRequestBody body) {
        return bucketUploadPart(defaultBucket(), key, uploadId, partNumber, body);
    }

    /**
     * 生成分片上传预签名 URL（默认存储桶）。
     */
    @Override
    public String presignUploadPartUrl(String key, String uploadId, int partNumber, Duration expiredTime) {
        return bucketPresignUploadPartUrl(defaultBucket(), key, uploadId, partNumber, expiredTime);
    }

    /**
     * 分页查询已上传分片（默认存储桶）。
     */
    @Override
    public List<PartUploadResult> listParts(String key, String uploadId, Integer maxParts, Integer partNumberMarker) {
        return bucketListParts(defaultBucket(), key, uploadId, maxParts, partNumberMarker);
    }

    /**
     * 合并分片完成上传（默认存储桶）。
     */
    @Override
    public PutObjectResult completeMultipartUpload(String key, String uploadId, Collection<PartUploadResult> parts) {
        return bucketCompleteMultipartUpload(defaultBucket(), key, uploadId, parts);
    }

    /**
     * 取消分片上传并释放未合并分片（默认存储桶）。
     */
    @Override
    public void abortMultipartUpload(String key, String uploadId) {
        bucketAbortMultipartUpload(defaultBucket(), key, uploadId);
    }

    /**
     * 执行自定义下载请求。
     *
     * @param getObjectRequestBuilderConsumer GetObject 请求构建回调
     * @param responseTransformer             下载响应转换器
     * @param transferListeners               传输监听器集合
     * @param <T>                             下载结果类型
     * @return 下载结果
     */
    @Override
    public <T> T doCustomDownload(Consumer<GetObjectRequest.Builder> getObjectRequestBuilderConsumer, AsyncResponseTransformer<GetObjectResponse, T> responseTransformer, Collection<TransferListener> transferListeners) {
        try {
            DownloadRequest<T> downloadRequest = DownloadRequest.builder()
                .responseTransformer(responseTransformer)
                .getObjectRequest(getObjectRequestBuilderConsumer)
                .transferListeners(transferListeners)
                .build();
            return s3TransferManager.download(downloadRequest)
                .completionFuture()
                .join()
                .result();
        } catch (Exception e) {
            throw toStorageException(e);
        }
    }

    /**
     * 将指定存储桶对象下载到订阅器。
     *
     * @param bucket             存储桶名称
     * @param key                对象键
     * @param downloadSubscriber 下载订阅器
     * @return 下载结果
     */
    @Override
    public GetObjectResult bucketDownload(String bucket, String key, OutputStreamDownloadSubscriber downloadSubscriber) {
        try {
            ResponsePublisher<GetObjectResponse> publisher = doCustomDownload(builder -> builder.bucket(bucket).key(key), AsyncResponseTransformer.toPublisher(), null);
            GetObjectResult getObjectResult = buildGetObjectResult(key, publisher.response());
            publisher.subscribe(downloadSubscriber).join();
            return getObjectResult;
        } catch (Exception e) {
            throw toStorageException(e);
        }
    }

    /**
     * 将指定存储桶对象下载到转换器。
     *
     * @param bucket              存储桶名称
     * @param key                 对象键
     * @param downloadTransformer 下载转换器
     * @param <T>                 下载结果类型
     * @return 下载结果
     */
    @Override
    public <T> T bucketDownload(String bucket, String key, BiFunction<GetObjectResult, InputStream, T> downloadTransformer) {
        try (ResponseInputStream<GetObjectResponse> responseInputStream = doCustomDownload(builder -> builder.bucket(bucket).key(key), AsyncResponseTransformer.toBlockingInputStream(), null)) {
            GetObjectResponse response = responseInputStream.response();
            GetObjectResult getObjectResult = buildGetObjectResult(key, response);
            return downloadTransformer.apply(getObjectResult, responseInputStream);
        } catch (Exception e) {
            throw toStorageException(e);
        }
    }

    /**
     * 将指定存储桶对象下载到本地路径。
     *
     * @param bucket 存储桶名称
     * @param key    对象键
     * @param path   本地路径
     * @return 下载结果
     */
    @Override
    public GetObjectResult bucketDownload(String bucket, String key, Path path) {
        try (OutputStream out = Files.newOutputStream(path)) {
            return bucketDownload(bucket, key, out);
        } catch (Exception e) {
            throw toStorageException(e);
        }
    }

    /**
     * 将指定存储桶对象下载到文件。
     *
     * @param bucket 存储桶名称
     * @param key    对象键
     * @param file   本地文件
     * @return 下载结果
     */
    @Override
    public GetObjectResult bucketDownload(String bucket, String key, File file) {
        try (FileOutputStream out = new FileOutputStream(file)) {
            return bucketDownload(bucket, key, out);
        } catch (Exception e) {
            throw toStorageException(e);
        }
    }

    /**
     * 将指定存储桶对象下载到随机访问文件。
     *
     * @param bucket 存储桶名称
     * @param key    对象键
     * @param file   随机访问文件
     * @return 下载结果
     */
    @Override
    public GetObjectResult bucketDownload(String bucket, String key, RandomAccessFile file) {
        return bucketDownload(bucket, key, file.getChannel());
    }

    /**
     * 将指定存储桶对象下载到可写通道。
     *
     * @param bucket  存储桶名称
     * @param key     对象键
     * @param channel 可写通道
     * @return 下载结果
     */
    @Override
    public GetObjectResult bucketDownload(String bucket, String key, WritableByteChannel channel) {
        return bucketDownload(bucket, key, OutputStreamDownloadSubscriber.create(channel));
    }

    /**
     * 将指定存储桶对象下载到输出流。
     *
     * @param bucket 存储桶名称
     * @param key    对象键
     * @param out    输出流
     * @return 下载结果
     */
    @Override
    public GetObjectResult bucketDownload(String bucket, String key, OutputStream out) {
        return bucketDownload(bucket, key, OutputStreamDownloadSubscriber.create(out));
    }

    /**
     * 根据 S3 响应构建下载结果。
     *
     * @param key      对象键
     * @param response S3 下载响应
     * @return 下载结果
     */
    private GetObjectResult buildGetObjectResult(String key, GetObjectResponse response) {
        return GetObjectResult.form(
            key,
            response.eTag(),
            response.lastModified().atOffset(ZoneOffset.UTC).toLocalDateTime(),
            response.contentLength(),
            response.contentType(),
            response.contentDisposition(),
            response.contentRange(),
            response.contentEncoding(),
            response.contentLanguage(),
            response.metadata()
        );
    }

    /**
     * 删除指定存储桶中的对象。
     *
     * @param bucket 存储桶名称
     * @param key    对象键
     * @return 是否删除成功
     */
    @Override
    public boolean bucketDelete(String bucket, String key) {
        try {
            s3AsyncClient.deleteObject(builder -> builder.bucket(bucket).key(key)).join();
            return true;
        } catch (Exception e) {
            throw toStorageException(e);
        }
    }

    /**
     * 查询指定存储桶中的对象信息，不下载对象内容。
     *
     * @param bucket 存储桶名称
     * @param key    对象键
     * @return 对象信息
     */
    @Override
    public ObjectInfoResult bucketHeadObject(String bucket, String key) {
        try {
            HeadObjectResponse response = s3AsyncClient.headObject(builder ->
                builder.bucket(bucket)
                    .key(key)
            ).join();
            return new ObjectInfoResult(
                key,
                response.eTag(),
                response.lastModified().atOffset(ZoneOffset.UTC).toLocalDateTime(),
                response.contentLength(),
                response.contentType(),
                response.contentDisposition(),
                response.metadata()
            );
        } catch (Exception e) {
            throw toStorageException(e);
        }
    }

    /**
     * 按前缀分页列举指定存储桶中的对象。
     *
     * @param bucket            存储桶名称
     * @param prefix            对象键前缀，为 null 时列举全部对象
     * @param continuationToken 上一页游标，为 null 时查询第一页
     * @param maxKeys           每页最大对象数，为 null 时使用服务端默认值
     * @return 当前页对象及下一页游标
     */
    @Override
    public ObjectListResult bucketListObjects(String bucket, String prefix, String continuationToken, Integer maxKeys) {
        try {
            ListObjectsV2Response response = s3AsyncClient.listObjectsV2(builder ->
                builder.bucket(bucket)
                    .prefix(prefix)
                    .continuationToken(continuationToken)
                    .maxKeys(maxKeys)
            ).join();
            List<ObjectListResult.Item> items = response.contents().stream()
                .map(item -> new ObjectListResult.Item(
                    item.key(),
                    item.eTag(),
                    item.lastModified().atOffset(ZoneOffset.UTC).toLocalDateTime(),
                    item.size()
                ))
                .toList();
            return new ObjectListResult(items, response.nextContinuationToken());
        } catch (Exception e) {
            throw toStorageException(e);
        }
    }

    /**
     * 将对象复制到目标存储桶。
     *
     * @param sourceBucket      源存储桶名称
     * @param sourceKey         源对象键
     * @param destinationBucket 目标存储桶名称
     * @param destinationKey    目标对象键
     * @return 目标对象的 ETag
     */
    @Override
    public String bucketCopyObject(String sourceBucket, String sourceKey, String destinationBucket, String destinationKey) {
        try {
            CopyObjectResponse response = s3AsyncClient.copyObject(builder ->
                builder.sourceBucket(sourceBucket)
                    .sourceKey(sourceKey)
                    .destinationBucket(destinationBucket)
                    .destinationKey(destinationKey)
            ).join();
            return response.copyObjectResult().eTag();
        } catch (Exception e) {
            throw toStorageException(e);
        }
    }

    /**
     * 批量删除指定存储桶中的对象，并保留逐项失败信息。
     *
     * @param bucket 存储桶名称
     * @param keys   对象键，数量为 1 到 1000 个
     * @return 已删除的对象键及逐项失败信息
     */
    @Override
    public DeleteObjectsResult bucketDeleteObjects(String bucket, Collection<String> keys) {
        Assert.isTrue(keys != null && !keys.isEmpty() && keys.size() <= 1000, "批量删除需提供 1 到 1000 个对象键");
        try {
            List<ObjectIdentifier> objects = keys.stream()
                .map(key -> ObjectIdentifier.builder().key(key).build())
                .toList();
            DeleteObjectsResponse response = s3AsyncClient.deleteObjects(builder ->
                builder.bucket(bucket)
                    .delete(delete -> delete.objects(objects))
            ).join();
            return new DeleteObjectsResult(
                response.deleted().stream().map(DeletedObject::key).toList(),
                response.errors().stream()
                    .map(error -> new DeleteObjectsResult.Error(error.key(), error.code(), error.message()))
                    .toList()
            );
        } catch (Exception e) {
            throw toStorageException(e);
        }
    }

    /**
     * 查询指定存储桶中对象的标签。
     *
     * @param bucket 存储桶名称
     * @param key    对象键
     * @return 对象标签
     */
    @Override
    public Map<String, String> bucketGetObjectTags(String bucket, String key) {
        try {
            GetObjectTaggingResponse response = s3AsyncClient.getObjectTagging(builder ->
                builder.bucket(bucket)
                    .key(key)
            ).join();
            Map<String, String> tags = new LinkedHashMap<>();
            response.tagSet().forEach(tag -> tags.put(tag.key(), tag.value()));
            return tags;
        } catch (Exception e) {
            throw toStorageException(e);
        }
    }

    /**
     * 替换指定存储桶中对象的全部标签。
     *
     * @param bucket 存储桶名称
     * @param key    对象键
     * @param tags   新标签，为空时删除全部标签
     */
    @Override
    public void bucketPutObjectTags(String bucket, String key, Map<String, String> tags) {
        Objects.requireNonNull(tags, "tags");
        if (tags.isEmpty()) {
            bucketDeleteObjectTags(bucket, key);
            return;
        }
        try {
            List<Tag> tagSet = tags.entrySet().stream()
                .map(entry -> Tag.builder().key(entry.getKey()).value(entry.getValue()).build())
                .toList();
            s3AsyncClient.putObjectTagging(builder ->
                builder.bucket(bucket)
                    .key(key)
                    .tagging(tagging -> tagging.tagSet(tagSet))
            ).join();
        } catch (Exception e) {
            throw toStorageException(e);
        }
    }

    /**
     * 删除指定存储桶中对象的全部标签。
     *
     * @param bucket 存储桶名称
     * @param key    对象键
     */
    @Override
    public void bucketDeleteObjectTags(String bucket, String key) {
        try {
            s3AsyncClient.deleteObjectTagging(builder ->
                builder.bucket(bucket)
                    .key(key)
            ).join();
        } catch (Exception e) {
            throw toStorageException(e);
        }
    }

    /**
     * 生成指定存储桶对象的下载预签名 URL。
     *
     * @param bucket      存储桶名称
     * @param key         对象键
     * @param expiredTime 过期时间
     * @return 预签名下载 URL
     */
    @Override
    public String bucketPresignGetUrl(String bucket, String key, Duration expiredTime) {
        if (useBucketBoundDomain(bucket)) {
            return bucketBoundDomainPresignUrl(SdkHttpMethod.GET, key, expiredTime, Collections.emptyMap());
        }
        try {
            return s3Presigner.presignGetObject(getObjectPresignRequestBuilder -> {
                    getObjectPresignRequestBuilder.signatureDuration(expiredTime)
                        .getObjectRequest(getObjectRequestBuilder -> getObjectRequestBuilder.bucket(bucket).key(key));
                })
                .url()
                .toExternalForm();
        } catch (Exception e) {
            throw toStorageException(e);
        }
    }

    /**
     * 生成指定存储桶对象的附件下载预签名 URL。
     *
     * @param bucket      存储桶名称
     * @param key         对象键
     * @param expiredTime URL 有效期
     * @param fileName    下载时使用的文件名
     * @return 附件下载预签名 URL
     */
    @Override
    public String bucketPresignDownloadUrl(String bucket, String key, Duration expiredTime, String fileName) {
        Objects.requireNonNull(fileName, "fileName");
        String disposition = "attachment; filename*=UTF-8''" + SdkHttpUtils.urlEncode(fileName);
        if (useBucketBoundDomain(bucket)) {
            return bucketBoundDomainPresignUrl(
                SdkHttpMethod.GET, key, expiredTime, Collections.emptyMap(),
                Map.of("response-content-disposition", disposition)
            );
        }
        try {
            return s3Presigner.presignGetObject(builder -> {
                    builder.signatureDuration(expiredTime)
                        .getObjectRequest(request -> request.bucket(bucket)
                            .key(key)
                            .responseContentDisposition(disposition));
                })
                .url()
                .toExternalForm();
        } catch (Exception e) {
            throw toStorageException(e);
        }
    }

    /**
     * 生成指定存储桶对象的上传预签名 URL。
     *
     * @param bucket      存储桶名称
     * @param key         对象键
     * @param expiredTime 过期时间
     * @param metadata    对象元数据
     * @return 预签名上传 URL
     */
    @Override
    public String bucketPresignPutUrl(String bucket, String key, Duration expiredTime, Map<String, String> metadata) {
        if (useBucketBoundDomain(bucket)) {
            return bucketBoundDomainPresignUrl(SdkHttpMethod.PUT, key, expiredTime, metadata);
        }
        try {
            return s3Presigner.presignPutObject(putObjectPresignRequestBuilder -> {
                    putObjectPresignRequestBuilder.signatureDuration(expiredTime)
                        .putObjectRequest(putObjectRequestBuilder -> putObjectRequestBuilder.bucket(bucket).key(key).metadata(metadata));
                })
                .url()
                .toExternalForm();
        } catch (Exception e) {
            throw toStorageException(e);
        }
    }

    /**
     * 是否使用已绑定默认桶的自定义域名生成无桶名预签名 URL。
     *
     * @param bucket 存储桶名称
     * @return 是否使用自定义域名签名
     */
    private boolean useBucketBoundDomain(String bucket) {
        return config.domain()
            .filter(StringUtils::isNotBlank)
            .isPresent() && config.bucket()
            .filter(defaultBucket -> Objects.equals(defaultBucket, bucket))
            .isPresent();
    }

    /**
     * 使用绑定默认桶的自定义域名生成预签名 URL，避免 S3 SDK 自动拼接桶名。
     *
     * @param method      HTTP 方法
     * @param key         对象键
     * @param expiredTime 过期时间
     * @param metadata    对象元数据
     * @return 预签名 URL
     */
    private String bucketBoundDomainPresignUrl(SdkHttpMethod method, String key, Duration expiredTime, Map<String, String> metadata) {
        return bucketBoundDomainPresignUrl(method, key, expiredTime, metadata, Collections.emptyMap());
    }

    /**
     * 为绑定桶域名签名，同时包含分片上传等请求的查询参数。
     *
     * @param method          HTTP 方法
     * @param key             对象键
     * @param expiredTime     签名有效期
     * @param metadata        对象元数据
     * @param queryParameters 待签名查询参数
     * @return 预签名 URL
     */
    private String bucketBoundDomainPresignUrl(SdkHttpMethod method, String key, Duration expiredTime, Map<String, String> metadata, Map<String, String> queryParameters) {
        try {
            URI domainUri = URI.create(config.getDomainUrl());
            SdkHttpFullRequest.Builder requestBuilder = SdkHttpFullRequest.builder()
                .method(method)
                .uri(domainUri)
                .encodedPath(bucketBoundDomainPath(domainUri, key));
            queryParameters.forEach(requestBuilder::putRawQueryParameter);
            if (metadata != null) {
                metadata.forEach((metadataKey, metadataValue) -> {
                    if (StringUtils.isNotBlank(metadataKey)) {
                        requestBuilder.putHeader("x-amz-meta-" + metadataKey, String.valueOf(metadataValue));
                    }
                });
            }
            AwsCredentialsIdentity credentials = AwsCredentialsIdentity.create(
                config.accessKey()
                    .filter(StringUtils::isNotBlank)
                    .orElseThrow(() -> S3StorageException.form("accessKey is not configured.")),
                config.secretKey()
                    .filter(StringUtils::isNotBlank)
                    .orElseThrow(() -> S3StorageException.form("secretKey is not configured."))
            );
            Clock signingClock = Clock.fixed(Instant.now(), ZoneOffset.UTC);
            return AwsV4HttpSigner.create()
                .sign(SignRequest.builder(credentials)
                    .request(requestBuilder.build())
                    .putProperty(AwsV4HttpSigner.REGION_NAME, config.region().orElse(Region.US_EAST_1).id())
                    .putProperty(AwsV4FamilyHttpSigner.SERVICE_SIGNING_NAME, "s3")
                    .putProperty(AwsV4FamilyHttpSigner.AUTH_LOCATION, AwsV4FamilyHttpSigner.AuthLocation.QUERY_STRING)
                    .putProperty(AwsV4FamilyHttpSigner.PAYLOAD_SIGNING_ENABLED, false)
                    .putProperty(AwsV4FamilyHttpSigner.EXPIRATION_DURATION, expiredTime)
                    .putProperty(HttpSigner.SIGNING_CLOCK, signingClock)
                    .putProperty(AwsV4FamilyHttpSigner.DOUBLE_URL_ENCODE, false)
                    .putProperty(AwsV4FamilyHttpSigner.NORMALIZE_PATH, false)
                    .build())
                .request()
                .getUri()
                .toString();
        } catch (Exception e) {
            throw toStorageException(e);
        }
    }

    /**
     * 构建绑定桶域名下的对象访问路径。
     *
     * @param domainUri 自定义域名 URI
     * @param key       对象键
     * @return 编码后的访问路径
     */
    private String bucketBoundDomainPath(URI domainUri, String key) {
        String basePath = Optional.ofNullable(domainUri.getRawPath())
            .filter(StringUtils::isNotBlank)
            .filter(path -> !"/".equals(path))
            .orElse("");
        String objectPath = SdkHttpUtils.urlEncodeIgnoreSlashes(key);
        if (!basePath.startsWith("/")) {
            basePath = "/" + basePath;
        }
        if (!basePath.endsWith("/")) {
            basePath = basePath + "/";
        }
        return basePath + objectPath;
    }

    /**
     * 将原始对象键编码为桶地址下的 URL 路径。
     */
    private String objectUrl(String bucket, String key) {
        String base = config.getBucketUrl(bucket);
        return (base.endsWith("/") ? base : base + "/") + SdkHttpUtils.urlEncodeIgnoreSlashes(key);
    }

    /**
     * 上传本地路径文件到默认存储桶。
     *
     * @param key     对象键
     * @param path    文件路径
     * @param options 上传选项
     * @return 上传结果
     */
    @Override
    public PutObjectResult upload(String key, Path path, Options options) {
        return bucketUpload(defaultBucket(), key, path, options);
    }

    /**
     * 上传本地路径文件到默认存储桶。
     *
     * @param key  对象键
     * @param path 文件路径
     * @return 上传结果
     */
    @Override
    public PutObjectResult upload(String key, Path path) {
        return bucketUpload(defaultBucket(), key, path);
    }

    /**
     * 上传文件到默认存储桶。
     *
     * @param key     对象键
     * @param file    文件对象
     * @param options 上传选项
     * @return 上传结果
     */
    @Override
    public PutObjectResult upload(String key, File file, Options options) {
        return bucketUpload(defaultBucket(), key, file, options);
    }

    /**
     * 上传文件到默认存储桶。
     *
     * @param key  对象键
     * @param file 文件对象
     * @return 上传结果
     */
    @Override
    public PutObjectResult upload(String key, File file) {
        return bucketUpload(defaultBucket(), key, file);
    }

    /**
     * 上传随机访问文件到默认存储桶。
     *
     * @param key     对象键
     * @param file    随机访问文件
     * @param options 上传选项
     * @return 上传结果
     */
    @Override
    public PutObjectResult upload(String key, RandomAccessFile file, Options options) {
        return bucketUpload(defaultBucket(), key, file, options);
    }

    /**
     * 上传随机访问文件到默认存储桶。
     *
     * @param key  对象键
     * @param file 随机访问文件
     * @return 上传结果
     */
    @Override
    public PutObjectResult upload(String key, RandomAccessFile file) {
        return bucketUpload(defaultBucket(), key, file);
    }

    /**
     * 上传可读通道数据到默认存储桶。
     *
     * @param key           对象键
     * @param channel       可读通道
     * @param contentLength 内容长度
     * @param options       上传选项
     * @return 上传结果
     */
    @Override
    public PutObjectResult upload(String key, ReadableByteChannel channel, long contentLength, Options options) {
        return bucketUpload(defaultBucket(), key, channel, contentLength, options);
    }

    /**
     * 上传可读通道数据到默认存储桶。
     *
     * @param key           对象键
     * @param channel       可读通道
     * @param contentLength 内容长度
     * @return 上传结果
     */
    @Override
    public PutObjectResult upload(String key, ReadableByteChannel channel, long contentLength) {
        return bucketUpload(defaultBucket(), key, channel, contentLength);
    }

    /**
     * 上传输入流数据到默认存储桶。
     *
     * @param key           对象键
     * @param in            输入流
     * @param contentLength 内容长度
     * @param options       上传选项
     * @return 上传结果
     */
    @Override
    public PutObjectResult upload(String key, InputStream in, long contentLength, Options options) {
        return bucketUpload(defaultBucket(), key, in, contentLength, options);
    }

    /**
     * 上传输入流数据到默认存储桶。
     *
     * @param key           对象键
     * @param in            输入流
     * @param contentLength 内容长度
     * @return 上传结果
     */
    @Override
    public PutObjectResult upload(String key, InputStream in, long contentLength) {
        return bucketUpload(defaultBucket(), key, in, contentLength);
    }

    /**
     * 上传字节数组到默认存储桶。
     *
     * @param key     对象键
     * @param data    字节数组
     * @param options 上传选项
     * @return 上传结果
     */
    @Override
    public PutObjectResult upload(String key, byte[] data, Options options) {
        return bucketUpload(defaultBucket(), key, data, options);
    }

    /**
     * 上传字节数组到默认存储桶。
     *
     * @param key  对象键
     * @param data 字节数组
     * @return 上传结果
     */
    @Override
    public PutObjectResult upload(String key, byte[] data) {
        return bucketUpload(defaultBucket(), key, data);
    }

    /**
     * 将默认存储桶对象下载到订阅器。
     *
     * @param key                对象键
     * @param downloadSubscriber 下载订阅器
     * @return 下载结果
     */
    @Override
    public GetObjectResult download(String key, OutputStreamDownloadSubscriber downloadSubscriber) {
        return bucketDownload(defaultBucket(), key, downloadSubscriber);
    }

    /**
     * 将默认存储桶对象下载到转换器。
     *
     * @param key                 对象键
     * @param downloadTransformer 下载转换器
     * @param <T>                 下载结果类型
     * @return 下载结果
     */
    @Override
    public <T> T download(String key, BiFunction<GetObjectResult, InputStream, T> downloadTransformer) {
        return bucketDownload(defaultBucket(), key, downloadTransformer);
    }

    /**
     * 将默认存储桶对象下载到本地路径。
     *
     * @param key  对象键
     * @param path 本地路径
     * @return 下载结果
     */
    @Override
    public GetObjectResult download(String key, Path path) {
        return bucketDownload(defaultBucket(), key, path);
    }

    /**
     * 将默认存储桶对象下载到文件。
     *
     * @param key  对象键
     * @param file 本地文件
     * @return 下载结果
     */
    @Override
    public GetObjectResult download(String key, File file) {
        return bucketDownload(defaultBucket(), key, file);
    }

    /**
     * 将默认存储桶对象下载到随机访问文件。
     *
     * @param key  对象键
     * @param file 随机访问文件
     * @return 下载结果
     */
    @Override
    public GetObjectResult download(String key, RandomAccessFile file) {
        return bucketDownload(defaultBucket(), key, file);
    }

    /**
     * 将默认存储桶对象下载到可写通道。
     *
     * @param key     对象键
     * @param channel 可写通道
     * @return 下载结果
     */
    @Override
    public GetObjectResult download(String key, WritableByteChannel channel) {
        return bucketDownload(defaultBucket(), key, channel);
    }

    /**
     * 将默认存储桶对象下载到输出流。
     *
     * @param key 对象键
     * @param out 输出流
     * @return 下载结果
     */
    @Override
    public GetObjectResult download(String key, OutputStream out) {
        return bucketDownload(defaultBucket(), key, out);
    }

    /**
     * 删除默认存储桶中的对象。
     *
     * @param key 对象键
     * @return 是否删除成功
     */
    @Override
    public boolean delete(String key) {
        return bucketDelete(defaultBucket(), key);
    }

    /**
     * 查询默认存储桶中的对象信息。
     *
     * @param key 对象键
     * @return 对象信息
     */
    @Override
    public ObjectInfoResult headObject(String key) {
        return bucketHeadObject(defaultBucket(), key);
    }

    /**
     * 按前缀分页列举默认存储桶中的对象。
     *
     * @param prefix            对象键前缀，为 null 时列举全部对象
     * @param continuationToken 上一页游标，为 null 时查询第一页
     * @param maxKeys           每页最大对象数，为 null 时使用服务端默认值
     * @return 当前页对象及下一页游标
     */
    @Override
    public ObjectListResult listObjects(String prefix, String continuationToken, Integer maxKeys) {
        return bucketListObjects(defaultBucket(), prefix, continuationToken, maxKeys);
    }

    /**
     * 在默认存储桶中复制对象。
     *
     * @param sourceKey      源对象键
     * @param destinationKey 目标对象键
     * @return 目标对象的 ETag
     */
    @Override
    public String copyObject(String sourceKey, String destinationKey) {
        return bucketCopyObject(defaultBucket(), sourceKey, defaultBucket(), destinationKey);
    }

    /**
     * 批量删除默认存储桶中的对象。
     *
     * @param keys 对象键，数量为 1 到 1000 个
     * @return 已删除的对象键及逐项失败信息
     */
    @Override
    public DeleteObjectsResult deleteObjects(Collection<String> keys) {
        return bucketDeleteObjects(defaultBucket(), keys);
    }

    /**
     * 查询默认存储桶中对象的标签。
     *
     * @param key 对象键
     * @return 对象标签
     */
    @Override
    public Map<String, String> getObjectTags(String key) {
        return bucketGetObjectTags(defaultBucket(), key);
    }

    /**
     * 替换默认存储桶中对象的全部标签。
     *
     * @param key  对象键
     * @param tags 新标签，为空时删除全部标签
     */
    @Override
    public void putObjectTags(String key, Map<String, String> tags) {
        bucketPutObjectTags(defaultBucket(), key, tags);
    }

    /**
     * 删除默认存储桶中对象的全部标签。
     *
     * @param key 对象键
     */
    @Override
    public void deleteObjectTags(String key) {
        bucketDeleteObjectTags(defaultBucket(), key);
    }

    /**
     * 生成默认存储桶对象的下载预签名 URL。
     *
     * @param key         对象键
     * @param expiredTime 过期时间
     * @return 预签名下载 URL
     */
    @Override
    public String presignGetUrl(String key, Duration expiredTime) {
        return bucketPresignGetUrl(defaultBucket(), key, expiredTime);
    }

    /**
     * 生成默认存储桶对象的附件下载预签名 URL。
     *
     * @param key         对象键
     * @param expiredTime URL 有效期
     * @param fileName    下载时使用的文件名
     * @return 附件下载预签名 URL
     */
    @Override
    public String presignDownloadUrl(String key, Duration expiredTime, String fileName) {
        return bucketPresignDownloadUrl(defaultBucket(), key, expiredTime, fileName);
    }

    /**
     * 生成默认存储桶对象的上传预签名 URL。
     *
     * @param key         对象键
     * @param expiredTime 过期时间
     * @param metadata    对象元数据
     * @return 预签名上传 URL
     */
    @Override
    public String presignPutUrl(String key, Duration expiredTime, Map<String, String> metadata) {
        return bucketPresignPutUrl(defaultBucket(), key, expiredTime, metadata);
    }

    /**
     * 获取默认存储桶名称。
     *
     * @return 默认存储桶名称
     */
    private String defaultBucket() {
        return config.bucket()
            .filter(bucket -> !bucket.isBlank())
            .orElseThrow(() -> S3StorageException.form("bucket is not configured."));
    }

    /**
     * 合并默认前缀与业务前缀。
     *
     * @param defaultPrefix  默认前缀
     * @param businessPrefix 业务前缀
     * @return 合并后的前缀
     */
    private String mergePrefix(String defaultPrefix, String businessPrefix) {
        String left = normalizePrefix(defaultPrefix);
        String right = normalizePrefix(businessPrefix);
        if (left.isEmpty()) {
            return right;
        }
        if (right.isEmpty()) {
            return left;
        }
        return left + StringUtils.SLASH + right;
    }

    /**
     * 规范化对象键前缀。
     *
     * @param prefix 原始前缀
     * @return 规范化后的前缀
     */
    private String normalizePrefix(String prefix) {
        if (prefix == null) {
            return "";
        }
        String normalized = prefix.trim();
        while (normalized.startsWith(StringUtils.SLASH)) {
            normalized = normalized.substring(1);
        }
        while (normalized.endsWith(StringUtils.SLASH)) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        return normalized;
    }

    /**
     * 提取文件扩展名。
     *
     * @param fileName 文件名
     * @return 文件扩展名
     */
    private String suffix(String fileName) {
        if (fileName == null) {
            return "";
        }
        int index = fileName.lastIndexOf('.');
        if (index < 0) {
            return "";
        }
        return fileName.substring(index);
    }

    /**
     * 转换为统一的 S3 存储异常。
     *
     * @param e 原始异常
     * @return S3 存储异常
     */
    private S3StorageException toStorageException(Throwable e) {
        Throwable cause = unwrapAsyncException(e);
        if (cause instanceof S3StorageException ex) {
            return ex;
        }
        return S3StorageException.form(cause);
    }

    /**
     * 解包异步执行异常。
     *
     * @param e 原始异常
     * @return 根因异常
     */
    private Throwable unwrapAsyncException(Throwable e) {
        Throwable cause = e;
        while ((cause instanceof CompletionException || cause instanceof ExecutionException) && cause.getCause() != null) {
            cause = cause.getCause();
        }
        return cause;
    }

    /**
     * 关闭底层 S3 客户端资源。
     *
     * @throws Exception 关闭资源异常
     */
    @Override
    public void close() throws Exception {
        if (s3TransferManager != null) {
            s3TransferManager.close();
        }
        if (s3AsyncClient != null) {
            s3AsyncClient.close();
        }
        if (s3Presigner != null) {
            s3Presigner.close();
        }
        if (asyncExecutor != null) {
            asyncExecutor.close();
        }
        // 重置初始化状态为 false
        initialized.compareAndSet(true, false);
    }
}
