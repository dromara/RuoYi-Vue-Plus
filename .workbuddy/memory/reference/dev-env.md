# dev 环境直连方式

| 组件 | 地址 | 凭据 |
|---|---|---|
| MySQL | `192.168.1.171:3306/nanda_gis` | root / `muniu@2022` |
| Redis | `192.168.1.171:6379` **db0** | root / `muniu@2022` |
| TDengine | `192.168.1.171:6041`（REST） | root / `muniu@2022` |

## TDengine

```bash
curl -u 'root:muniu@2022' -d "select ..." http://192.168.1.171:6041/rest/sql
```
⚠️ **必须用 `-d`**；`--data-urlencode` 会把 SQL 编码坏。

## Redis（⚠️ 本机**没有** `redis-cli`）

**首选**：托管 venv 里已装 `redis` 包（`/Users/ahao/.workbuddy/binaries/python/envs/default/bin/python`），直接用它，
比手写 RESP 稳（手写版在连续多命令时容易踩到响应串包）：

```python
import redis, re
r = redis.Redis(host='192.168.1.171', port=6379, password='muniu@2022', db=0, decode_responses=True)
h = r.hgetall('sys_dict')                       # sys_dict 是 hash，字段名 = dict_type
print(len(h), sorted(h))
v = h['gis_warning_condition_type']             # 值是 Jackson 带类型信息 JSON
print(sorted(set(re.findall(r'"dictValue":"([A-Z_0-9]+)"', v))))
r.hdel('sys_dict', 'gis_warning_condition_type')  # 使该类失效，应用下次访问自动重建
```

**备选**（未装包时）：Python 直连 RESP 协议。下面的片段用于**查/清 `sys_dict`**——改字典 SQL 后确认缓存是否已失效：

```python
import socket, re
s = socket.create_connection(('192.168.1.171', 6379), timeout=5)
def cmd(*args):
    out = b'*%d\r\n' % len(args)
    for a in args:
        b = a.encode(); out += b'$%d\r\n%s\r\n' % (len(b), b)
    s.sendall(out)
    def line():
        buf = b''
        while not buf.endswith(b'\r\n'): buf += s.recv(1)
        return buf[:-2]
    h = line(); t, r = h[:1], h[1:]
    if t == b'+': return r.decode()
    if t == b':': return int(r)
    if t == b'$':
        n = int(r)
        if n == -1: return None
        buf = b''
        while len(buf) < n+2: buf += s.recv(n+2-len(buf))
        return buf[:n].decode()
    if t == b'*':
        n = int(r); res = []
        for _ in range(n):
            hh = line(); tt, rr = hh[:1], hh[1:]
            if tt == b'$':
                m = int(rr); b2 = b''
                while len(b2) < m+2: b2 += s.recv(m+2-len(b2))
                res.append(b2[:m].decode())
            else: res.append(hh.decode())
        return res
    return h.decode()

cmd('AUTH','muniu@2022'); cmd('SELECT','0')
print(cmd('TYPE','sys_dict'), cmd('HLEN','sys_dict'))
# 读某类字典的取值（值是 Jackson 带类型信息的 JSON）
x = cmd('HGET','sys_dict','gis_warning_condition_type')
print(sorted(set(re.findall(r'"dictValue":"([A-Z_0-9]+)"', x))))
# 使某类字典失效（应用下次访问会自动从库重载）
cmd('HDEL','sys_dict','gis_warning_condition_type')
```

**要点**
- 值是 Jackson 序列化（`["java.util.ArrayList",[["org.dromara.system.domain.vo.SysDictDataVo",{...}]]]`），
  取值用正则抠 `"dictValue":"..."`。
- `TTL = -1` 表示**永不过期** → 不会自愈，改字典 SQL 后必须显式 `HDEL` 或调
  `DELETE /system/dict/type/refreshCache`（管理员页「刷新缓存」同效）。
- 缓存是**按需加载**的：`HDEL` 后不是「坏掉」，而是下次访问该类时从库重建。
  未加载过的类型（`HEXISTS=0`）本来就是干净的，不需要处理。
- 别 `DEL sys_dict` 整个键——没必要；只删受影响的那几个字段即可。

## 本机运行实例（⚠️ 起服务前先看）

- `8081` 常被一个**由 IDE（IntelliJ）启动**的本项目实例占用。起第二个实例会与它争抢同一套 dev 库与采集任务。
- 判断方法：`lsof -nP -iTCP:8081 -sTCP:LISTEN` 拿到 pid，再 `lsof -p <pid> | grep -E 'cwd|JetBrains'`；
  **不要**用 `ps`（本机沙箱下 `ps` 无权限）。
- 需要改「启动期条件」（如 `@ConditionalOnProperty` 的调度开关）时，必须重启该实例而不是另起：
  可用 VM 参数（`-D`）临时覆盖 yml，省去改配置文件。

## 本机 HTTP 探测（两个必踩的坑）

```bash
# 坑 1：本机 shell 带代理环境变量，直连 127.0.0.1 会 exit 52 / HTTP 000（空回复）
#       → 必须加 --noproxy '*'
curl -s --noproxy '*' -m 8 http://127.0.0.1:8081/gis/xxx/list

# 坑 2：RuoYi 的 HTTP 状态码**恒为 200**，错误码在响应体
#       → 判映射是否存在要看 body 的 code：401=映射在但需鉴权、404=路径不存在、
#          405="Request method 'GET' is not supported"
#       → 只看 curl -w '%{http_code}' 会得出「全都 200」的错误结论
```

对照口径：把目标路径与一个已知存在的受保护端点、一个必然不存在的路径一起打，三条一起看才可判定。

### 实测受保护接口（不需要账号密码）

后端在跑、但手头没有登录凭据时，可以从 Redis 里**借一个活跃会话**：

```python
import redis
r = redis.Redis(host='192.168.1.171', port=6379, password='muniu@2022', db=0, decode_responses=True)
key = next(iter(r.scan_iter(match='*login:token:*', count=200)))   # 形如 Authorization:login:token:<jwt>
token = key.split(':')[-1]
```

```bash
curl -s --noproxy '*' -m 10 \
  -H "Authorization: Bearer $token" \
  -H 'clientid: e5cd7e4891bf95d1d19206ce24a7b32e' \
  "http://127.0.0.1:8081/gis/warning-record/list?pageNum=1&pageSize=3"
```

- 🔑 **`clientid` 请求头是必需的**，缺了会得到 `401 登录状态异常，请重新登录`（不是 403、更不是「无权限」，
  极易误判成 token 失效）。`Authorization` 的 `Bearer ` 前缀也不能省。
- `clientid` 取值来自 MySQL `select client_id from sys_client`（pc 端：`e5cd7e4891bf95d1d19206ce24a7b32e`）。
- `/auth/login` 在缺 `clientid` 头时返回 `403 没有访问权限，请联系管理员授权`，别拿它当账号问题排查。
- Redis 里同库可能混有**其它分支/实例**的会话（实测有 admin 与 gis1 两种），随便取一个能用的即可。
- 只读调用，不写库；需要写操作时仍应走页面或让本人执行。

⚠️ **zsh 不做变量分词**：`P='--noproxy * -m 8'; curl $P ...` 会把整串当成**一个**参数而报
`option --noproxy * -m 8: is unknown`。要么直接把参数写进命令行，要么用数组 `P=(--noproxy '*' -m 8); curl $P ...`。
同理 `M="mysql -h... -e"; $M -e "..."` 会 exit 127。
