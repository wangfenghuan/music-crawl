
# 网络歌曲爬虫系统

基于Java和SpringBoot的音乐爬虫系统，使用jsoup和Playwright实现歌曲搜索和播放链接获取。

## 技术栈

- **后端框架**: SpringBoot 3.x
- **HTML解析**: jsoup 1.17.2
- **无头浏览器**: Playwright 1.42.0
- **JSON处理**: Jackson
- **构建工具**: Maven
- **JDK版本**: 21

## 功能特性

### 1. 歌曲搜索接口
- **URL**: `POST /api/search`
- **功能**: 根据关键词搜索歌曲，返回歌曲列表（含歌曲名、歌手、详情页链接）
- **使用技术**: jsoup（静态页面解析）

### 2. 获取播放链接接口
- **URL**: `POST /api/play-url`
- **功能**: 根据歌曲详情页链接获取真实的MP3播放链接
- **使用技术**: Playwright（动态加载内容获取）

### 3. API签名认证
- 防止未授权访问
- 基于时间戳的防重放攻击机制
- 请求有效期验证（默认5分钟）

### 4. 反爬虫措施
- **随机User-Agent**: 模拟不同浏览器访问
- **随机延迟**: 减少访问频率（500-1500ms随机延迟）
- **请求头模拟**: 完整的浏览器请求头

## 项目结构

```
src/main/java/com/wfh/music/music/
├── config/                          # 配置类
│   ├── SignatureConfig.java        # 签名认证配置
│   └── WebMvcConfig.java           # MVC配置（拦截器注册）
├── controller/                      # 控制器
│   └── CrawlController.java        # 爬虫API控制器
├── interceptor/                     # 拦截器
│   └── SignatureInterceptor.java   # API签名认证拦截器
├── model/                          # 数据模型
│   ├── dto/
│   │   ├── MusicInfo.java         # 音乐信息DTO
│   ├── request/
│   │   ├── MusicPlayRequest.java  # 播放链接请求
│   │   └── MusicSearchRequest.java # 搜索请求
│   └── response/
│       └── ApiResponse.java       # 统一API响应
├── service/                        # 服务层
│   ├── CrawlService.java          # 搜索服务（jsoup）
│   └── PlaywrightService.java     # Playwright服务
└── util/
    └── AntiCrawlUtils.java        # 反爬虫工具类
```

## 安装与运行

### 1. 安装依赖

```bash
mvn clean install
```

### 2. 安装Playwright浏览器

项目会自动下载Playwright的浏览器驱动，如果需要手动安装：

```bash
mvn exec:java -Dexec.mainClass="com.microsoft.playwright.CLI" -Dexec.args="install"
```

### 3. 运行项目

```bash
mvn spring-boot:run
```

### 4. 配置文件

在 `application.yml` 或 `application.properties` 中配置：

```yaml
api:
  signature:
    enabled: true                    # 是否启用签名认证
    app-key: your-app-key           # 应用Key
    app-secret: your-app-secret     # 应用密钥（用于签名计算）
    timestamp-validity: 300000      # 时间戳有效期（毫秒）
```

## API 使用说明

### 1. API认证方式

系统支持两种认证方式，**默认推荐使用 API Key 方式**（更简单）：

#### 方式一：API Key 认证（推荐⭐）

在请求头中添加：

```http
X-API-Key: your-api-key
```

**特点**：
- 简单直接，只需一个请求头
- 适合快速集成和测试
- 生产环境建议使用

#### 方式二：签名认证（传统方式）

所有 POST 请求需要添加以下请求头：

```http
X-App-Key: your-app-key
X-Timestamp: 1700000000000          # 当前时间戳（毫秒）
X-Nonce: random-string              # 随机字符串
X-Signature: signature-value         # 签名
```

**特点**：
- 更安全，有防重放攻击机制
- 签名有效期5分钟
- 适合对安全性要求高的场景

**签名生成算法**：

```java
// 1. 准备参数（按key排序）
map.put("appKey", appKey);
map.put("timestamp", timestamp);
map.put("nonce", nonce);

// 2. 拼接字符串
String stringToSign = "appKey=xxx&nonce=yyy&timestamp=zzz&appSecret=your-secret";

// 3. MD5加密并转为大写
String signature = MD5(stringToSign).toUpperCase();
```

**认证优先级**：
- 如果请求包含 `X-API-Key`，则使用 API Key 认证
- 如果没有 `X-API-Key`，则使用签名认证
- 两种方式可以共存，系统会自动选择

### 2. 搜索歌曲

**请求**: `POST /api/search`

**请求体**:

```json
{
  "keyword": "周杰伦"
}
```

**成功响应**:

```json
{
  "code": 0,
  "message": "success",
  "data": [
    {
      "songId": "228908",
      "title": "晴天",
      "singer": "周杰伦",
      "playUrl": null,
      "detailPageUrl": "https://www.gequbao.com/music/228908"
    },
    ...
  ]
}
```

### 3. 获取播放链接

**请求**: `POST /api/play-url`

**请求体**:

```json
{
  "detailPageUrl": "https://www.gequbao.com/music/440615",
  "title": "花海",
  "singer": "周杰伦"
}
```

**成功响应**:

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "songId": "440615",
    "title": "花海",
    "singer": "周杰伦",
    "playUrl": "https://er-sycdn.kuwo.cn/.../audio.mp3",
    "detailPageUrl": "https://www.gequbao.com/music/440615"
  }
}
```

## 前端调用示例

### JavaScript

#### 方式一：使用 API Key（推荐⭐）

```javascript
// 搜索歌曲
async function searchMusic(keyword) {
  const response = await fetch('/api/search', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      'X-API-Key': 'music-api-key-123456'  // 只需这一个请求头
    },
    body: JSON.stringify({ keyword: keyword })
  });

  return await response.json();
}

// 获取播放链接
async function getPlayUrl(detailPageUrl, title, singer) {
  const response = await fetch('/api/play-url', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      'X-API-Key': 'music-api-key-123456'  // 只需这一个请求头
    },
    body: JSON.stringify({
      detailPageUrl: detailPageUrl,
      title: title,
      singer: singer
    })
  });

  return await response.json();
}

// 调用示例
searchMusic('周杰伦').then(result => {
  console.log(result);
});
```

#### 方式二：使用签名（更复杂但更安全）

```javascript
// 生成签名
function generateSignature(appKey, timestamp, nonce, appSecret) {
  // 按key排序
  const params = {
    appKey: appKey,
    nonce: nonce,
    timestamp: timestamp
  };

  // 拼接字符串
  let stringToSign = '';
  Object.keys(params).sort().forEach((key, index) => {
    if (index > 0) stringToSign += '&';
    stringToSign += `${key}=${params[key]}`;
  });
  stringToSign += `&appSecret=${appSecret}`;

  // MD5加密（这里使用crypto-js）
  return CryptoJS.MD5(stringToSign).toString().toUpperCase();
}

// 搜索歌曲
async function searchMusic(keyword) {
  const timestamp = Date.now().toString();
  const nonce = Math.random().toString(36).substring(2);

  const signature = generateSignature('music-app-key', timestamp, nonce, 'music-app-secret-123456');

  const response = await fetch('/api/search', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      'X-App-Key': 'music-app-key',
      'X-Timestamp': timestamp,
      'X-Nonce': nonce,
      'X-Signature': signature
    },
    body: JSON.stringify({ keyword: keyword })
  });

  return await response.json();
}

// 获取播放链接
async function getPlayUrl(detailPageUrl, title, singer) {
  const timestamp = Date.now().toString();
  const nonce = Math.random().toString(36).substring(2);

  const signature = generateSignature('music-app-key', timestamp, nonce, 'music-app-secret-123456');

  const response = await fetch('/api/play-url', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      'X-App-Key': 'music-app-key',
      'X-Timestamp': timestamp,
      'X-Nonce': nonce,
      'X-Signature': signature
    },
    body: JSON.stringify({
      detailPageUrl: detailPageUrl,
      title: title,
      singer: singer
    })
  });

  return await response.json();
}
```

## 注意事项

1. **目标网站**: 本项目针对 https://www.gequbao.com 开发，如果网站结构变化需要相应调整解析逻辑

2. **Playwright**: 首次运行会自动下载浏览器驱动，可能需要科学上网

3. **API限制**:
   - 搜索接口每次最多返回50条结果
   - 接口添加了随机延迟，请勿频繁调用

4. **法律声明**:
   - 本项目仅供学习和个人使用
   - 请遵守目标网站的使用条款
   - 请勿用于商业用途

5. **错误处理**:
   - 网络请求失败会自动重试
   - 详细的日志记录便于排查问题

## 依赖说明

- **SpringBoot**: Web MVC框架
- **Jsoup**: 强大的HTML解析库
- **Playwright**: 现代无头浏览器自动化工具
- **Jackson**: JSON序列化/反序列化
- **Apache Commons Lang**: 工具类库
- **Apache HttpClient**: HTTP客户端

## 许可证

MIT License

---

如有问题请提交Issue或联系开发者。
