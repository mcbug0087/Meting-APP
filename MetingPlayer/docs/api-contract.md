# Meting API 契约（以客户端源码为准）

本文档描述 MetingPlayer 实际使用的接口行为，逐条对照客户端实现（`data/remote/*`）整理，不依赖服务端文档的假设。上游实现见 [metowolf/MetingAPI](https://github.com/metowolf/MetingAPI)。

## 1. 请求形式

单端点、查询参数风格，不使用路径参数：

```
GET {baseUrl}?server={server}&type={type}&id={id}[&page=][&limit=][&search_type=][&br=][&cover=][&auth=]
```

| 参数 | 必填 | 说明 | 客户端来源 |
| --- | --- | --- | --- |
| `server` | 是 | 平台标识：`netease` / `tencent` / `kugou` / `kuwo` / `baidu` / `xiami` | `Platform.apiValue` |
| `type` | 是 | `song` / `search` / `playlist` / `url` / `pic` / `lrc` | 按功能固定传入 |
| `id` | 是 | 歌曲 ID、歌单 ID，`type=search` 时为关键词 | 歌曲的 `urlId` / `lyricId`；搜索关键词 |
| `page` | 否 | 搜索页码，从 1 开始 | 搜索结果分页 |
| `limit` | 否 | 搜索每页数量，客户端默认 30 | 搜索结果分页 |
| `search_type` | 否 | 平台搜索类型：网易云 `1/10/1000/1002`，腾讯 `1/10/1000`，酷狗 `1/2`，酷我/百度/虾米仅 `1` | `Platform.searchTypeOptions` |
| `br` | 否 | 音频码率：`2000` / `320` / `192` / `128`，默认 320 | 设置项 `br` 或降级序列 |
| `cover` | 否 | 封面尺寸（像素）：`1200` / `500` / `300`，默认 300 | 设置项 `cover` |
| `auth` | 否 | 服务端启用 AUTH 时的签名 | `MetingAuthSigner` |

参数拼接与 URL 编码规则见 `MetingUrlBuilder`：非 ASCII 关键词按 UTF-8 百分号编码；`baseUrl` 允许省略协议（自动补 `http://`），仅接受 `http` / `https`。

## 2. 响应形态

### 2.1 `type=song` / `type=search` / `type=playlist`

返回 **JSON 数组**，每个元素结构相同：

```json
[
  {
    "name": "歌曲名",
    "artist": "歌手A/歌手B",
    "url": "https://api.example.com/?server=netease&type=url&id=123&auth=...",
    "pic": "https://api.example.com/?server=netease&type=pic&id=456&auth=...",
    "lrc": "https://api.example.com/?server=netease&type=lrc&id=789&auth=..."
  }
]
```

客户端处理规则：

- `url` / `pic` / `lrc` 是**子请求链接**，不是直链；需要再次请求。
- 三个链接中的 `id` 可以不同：客户端分别解析出 `urlId`、`picId`、`lyricId`；缺失时回退到 `url` 的 `id`（`MetingApi.toSong`）。
- `artist` 以 `/` 分隔多个歌手，客户端拆分为列表。
- `search` 无结果时返回空数组 `[]`，客户端展示「无结果」而非错误。
- `playlist` 返回该歌单全部歌曲的数组。
- 非数组的 JSON 对象（含 `error` 字段）一律按错误处理。

### 2.2 `type=url`

- 成功：`302` 重定向到音频 CDN 直链，客户端读取 `Location`（相对地址会基于请求 URL 解析）。
- `200` 且 `Content-Length: 0`（空 body）：视为**该音质不可用**，客户端按 `2000 → 320 → 192 → 128` 降级重试；全部失败则提示「该歌曲暂无可用音源」。
- `200` 且非空 body：部分部署会直接 200 返回音频流，客户端直接使用该 URL。
- `401` / `403`：AUTH 校验失败。

### 2.3 `type=pic`

- 成功：`302` 重定向到封面图片（尺寸由 `cover` 决定）。
- 失败：`200` 空 body 或错误 JSON，客户端回退为占位图。

### 2.4 `type=lrc`

- 成功：`Content-Type: text/plain`（部分部署为 `text/html`）的 **LRC 纯文本**，不是 JSON。
- 客户端解析 `[mm:ss.xx]` 时间标签；行尾形如 `(中文翻译)` 的内容拆分为翻译字段，由设置项控制是否展示。
- 空 body 视为无歌词。

### 2.5 错误响应

统一为 JSON 对象：

```json
{ "error": "unknown song" }
```

| `error` 值 | 含义 | 客户端提示 |
| --- | --- | --- |
| `unknown song` | 该平台无此歌曲 | 该平台没有找到这首歌 |
| `unknown playlist id` | 歌单不存在或不可用 | 歌单不存在或不可用 |
| `unknown type` | `type` 不支持 | 服务端不支持该请求类型 |
| 其他 | 服务端内部错误 | 服务端返回错误：{原文} |

映射实现见 `NetworkErrorClassifier.fromBusinessError`。

## 3. AUTH 鉴权

- 仅对 `type=url`、`type=pic`、`type=lrc` 生效；`song` / `search` / `playlist` 不需要签名。
- 签名算法：

```
auth = lower_hex( HMAC_SHA1( key = secret, message = server + type + id ) )
```

- 客户端在构建子请求时自动追加 `auth` 参数（`AuthSigningInterceptor` / `MetingApi`），用户只需在设置页填写与 `AUTH` 环境变量一致的 secret。
- 校验失败时服务端返回 `403` 且 body 为空；客户端提示检查 secret。

## 4. 客户端行为约定

| 场景 | 客户端行为 |
| --- | --- |
| 未配置 Base URL | 直接提示先配置，不发起请求 |
| 搜索 | `type=search`，默认 `limit=30`，按页追加结果 |
| 播放 | 先按设置音质请求 `type=url`，失败按 `QualityLadder` 降级 |
| 封面 | 使用 `pic` 子链接；已下载歌曲优先本地封面 |
| 歌词 | 使用 `lyric` 子链接；按 `lyricId` 请求，可与音频 ID 不同 |
| 连接测试 | 以 `server=netease&type=search&id=test&limit=1` 探测，校验返回为数组 |
| 日志 | OkHttp 日志脱敏，不打印 `auth` 与 secret |

## 5. 与常见服务端描述的差异

- **不使用多端点**：客户端只请求一个 `baseUrl`，所有操作依靠 `type` 区分。
- **不假设 `pic`/`lrc` 与 `url` 同 ID**：分别从子链接中提取。
- **不把 200 空 body 当成功**：视为不可播放并触发降级。
- **`search_type` 不伪造**：客户端只展示各平台真实支持的类型。
- **虾米平台**：协议保留 `server=xiami`，但上游服务已停止，实际通常无音源。
