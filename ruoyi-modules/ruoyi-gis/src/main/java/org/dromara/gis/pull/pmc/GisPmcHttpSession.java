package org.dromara.gis.pull.pmc;

import java.util.Map;

/**
 * 污染源平台的 HTTP 会话边界。
 *
 * <p>把「发请求 + 带 Cookie + 不跟随重定向」这几件事收敛到一个接口后面，
 * 适配器只依赖该接口，测试就可以用离线 HTML 替身完整覆盖登录、回传与解析，
 * 不必联网（目标站点是县级政务平台，数据每天在变、也可能挂）。</p>
 *
 * @author Liu Hao
 */
public interface GisPmcHttpSession {

    /**
     * 发起 GET 请求。
     *
     * @param url            完整地址
     * @param timeoutSeconds 超时秒数
     * @return 响应
     */
    GisPmcHttpResponse get(String url, int timeoutSeconds);

    /**
     * 发起表单 POST 请求，**不跟随重定向**。
     *
     * <p>不跟随是必要的：登录成功与否只能从 302 与 {@code Set-Cookie} 上判断，
     * 一旦跟随重定向，最终响应里既看不到 302 也看不到登录 Cookie。</p>
     *
     * @param url            完整地址
     * @param form           表单字段
     * @param timeoutSeconds 超时秒数
     * @return 响应
     */
    GisPmcHttpResponse postForm(String url, Map<String, String> form, int timeoutSeconds);

    /**
     * 丢弃当前会话（清空 Cookie）。
     */
    void reset();
}
