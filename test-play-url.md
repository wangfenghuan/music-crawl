# 获取播放链接 - 测试指南

## 从搜索结果获取参数

根据 result.md，你已经获取到了歌曲列表。每首歌都有以下字段：
- `songId`: 歌曲ID
- `title`: 歌曲标题
- `singer`: 歌手
- `detailPageUrl`: 详情页链接（必需参数）

## 测试方式

### 方式一：使用 curl 测试

#### 示例 1：周杰伦《说好不哭》

```bash
curl -X POST http://localhost:8080/api/play-url \
  -H "Content-Type: application/json" \
  -H "X-API-Key: music-api-key-123456" \
  -d '{
    "detailPageUrl": "https://www.gequbao.net/search_music?song_id=440623&kwd=%E5%91%A8%E6%9D%B0%E4%BC%A6&title=%E8%AF%B4%E5%A5%BD%E7%9A%84%E5%B9%B8%E7%A6%8F%E5%91%A2&singer=%E5%91%A8%E6%9D%B0%E4%BC%A6",
    "title": "说好不哭",
    "singer": "周杰伦"
  }'
```

#### 示例 2：周杰伦《夜曲》

```bash
curl -X POST http://localhost:8080/api/play-url \
  -H "Content-Type: application/json" \
  -H "X-API-Key: music-api-key-123456" \
  -d '{
    "detailPageUrl": "https://www.gequbao.net/search_music?song_id=6874731&kwd=%E5%91%A8%E6%9D%B0%E4%BC%A6&title=%E5%A4%9C%E6%9B%B2&singer=%E5%91%A8%E6%9D%B0%E4%BC%A6",
    "title": "夜曲",
    "singer": "周杰伦"
  }'
```

#### 示例 3：只传必需参数（detailPageUrl）

```bash
curl -X POST http://localhost:8080/api/play-url \
  -H "Content-Type: application/json" \
  -H "X-API-Key: music-api-key-123456" \
  -d '{
    "detailPageUrl": "https://www.gequbao.net/search_music?song_id=3197116&kwd=%E5%91%A8%E6%9D%B0%E4%BC%A6&title=%E6%98%8E%E6%98%8E%E5%B0%B1&singer=%E5%91%A8%E6%9D%B0%E4%BC%A6"
  }'
```

### 方式二：使用 JavaScript (fetch)

```javascript
// 获取播放链接
async function getPlayUrl(song) {
  try {
    const response = await fetch('http://localhost:8080/api/play-url', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'X-API-Key': 'music-api-key-123456'
      },
      body: JSON.stringify({
        detailPageUrl: song.detailPageUrl,
        title: song.title,
        singer: song.singer
      })
    });

    const result = await response.json();

    if (result.code === 200) {
      console.log('成功获取播放链接:');
      console.log('歌曲:', result.data.title);
      console.log('歌手:', result.data.singer);
      console.log('播放链接:', result.data.playUrl);
      return result.data;
    } else {
      console.error('获取失败:', result.message);
    }
  } catch (error) {
    console.error('请求错误:', error);
  }
}

// 使用示例
const song = {
  detailPageUrl: "https://www.gequbao.net/search_music?song_id=440623&kwd=%E5%91%A8%E6%9D%B0%E4%BC%A6&title=%E8%AF%B4%E5%A5%BD%E7%9A%84%E5%B9%B8%E7%A6%8F%E5%91%A2&singer=%E5%91%A8%E6%9D%B0%E4%BC%A6",
  title: "说好不哭",
  singer: "周杰伦"
};

getPlayUrl(song);
```

### 方式三：使用 Postman

1. **创建新请求**
   - 类型: POST
   - URL: `http://localhost:8080/api/play-url`

2. **设置 Headers**
   - `Content-Type`: `application/json`
   - `X-API-Key`: `music-api-key-123456`

3. **设置 Body (raw JSON)**
```json
{
  "detailPageUrl": "https://www.gequbao.net/search_music?song_id=440623&kwd=%E5%91%A8%E6%9D%B0%E4%BC%A6&title=%E8%AF%B4%E5%A5%BD%E7%9A%84%E5%B9%B8%E7%A6%8F%E5%91%A2&singer=%E5%91%A8%E6%9D%B0%E4%BC%A6",
  "title": "说好不哭",
  "singer": "周杰伦"
}
```

### 方式四：批量测试（Python）

```python
import requests
import json

# API配置
API_URL = "http://localhost:8080/api/play-url"
API_KEY = "music-api-key-123456"

# 从result.md中获取的歌曲列表
songs = [
    {
        "detailPageUrl": "https://www.gequbao.net/search_music?song_id=440623&kwd=%E5%91%A8%E6%9D%B0%E4%BC%A6&title=%E8%AF%B4%E5%A5%BD%E7%9A%84%E5%B9%B8%E7%A6%8F%E5%91%A2&singer=%E5%91%A8%E6%9D%B0%E4%BC%A6",
        "title": "说好不哭",
        "singer": "周杰伦"
    },
    {
        "detailPageUrl": "https://www.gequbao.net/search_music?song_id=6874731&kwd=%E5%91%A8%E6%9D%B0%E4%BC%A6&title=%E5%A4%9C%E6%9B%B2&singer=%E5%91%A8%E6%9D%B0%E4%BC%A6",
        "title": "夜曲",
        "singer": "周杰伦"
    },
    {
        "detailPageUrl": "https://www.gequbao.net/search_music?song_id=3197116&kwd=%E5%91%A8%E6%9D%B0%E4%BC%A6&title=%E6%98%8E%E6%98%8E%E5%B0%B1&singer=%E5%91%A8%E6%9D%B0%E4%BC%A6",
        "title": "明明就",
        "singer": "周杰伦"
    }
]

# 请求头
headers = {
    "Content-Type": "application/json",
    "X-API-Key": API_KEY
}

# 批量获取播放链接
for i, song in enumerate(songs, 1):
    print(f"\n{'='*50}")
    print(f"正在获取第 {i} 首歌: {song['title']}")
    print(f"{'='*50}")

    try:
        response = requests.post(API_URL, headers=headers, data=json.dumps(song))
        result = response.json()

        if result['code'] == 200:
            data = result['data']
            print(f"✅ 成功获取播放链接!")
            print(f"歌曲: {data['title']}")
            print(f"歌手: {data['singer']}")
            print(f"播放链接: {data['playUrl']}")
        else:
            print(f"❌ 获取失败: {result['message']}")

    except Exception as e:
        print(f"❌ 请求错误: {e}")

print("\n" + "="*50)
print("批量测试完成!")
print("="*50)
```

## 预期响应

### 成功响应（200）

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "songId": "440623",
    "title": "说好不哭",
    "singer": "周杰伦",
    "detailPageUrl": "https://www.gequbao.net/search_music?song_id=440623&kwd=%E5%91%A8%E6%9D%B0%E4%BC%A6&title=%E8%AF%B4%E5%A5%BD%E7%9A%84%E5%B9%B8%E7%A6%8F%E5%91%A2&singer=%E5%91%A8%E6%9D%B0%E4%BC%A6",
    "playUrl": "https://music.cmjswf.com/yinyue/2023/0312/说好不哭-周杰伦.mp3"
  }
}
```

### 失败响应（401 - API Key错误）

```json
{
  "code": 401,
  "message": "无效的API Key",
  "data": null
}
```

### 失败响应（500 - 获取失败）

```json
{
  "code": 500,
  "message": "获取播放链接失败: 无法获取到有效的播放链接",
  "data": null
}
```

## 测试步骤

1. **确保应用正在运行**
   ```bash
   # 启动Spring Boot应用
   mvn spring-boot:run
   ```

2. **查看控制台输出**
   - Playwright会启动浏览器
   - 导航到详情页
   - 提取播放链接
   - 详细的日志信息

3. **选择一首歌曲测试**
   - 从result.md中任选一首歌
   - 复制其detailPageUrl
   - 使用上面的curl命令测试
   - 建议先测1首，成功后再批量测试

4. **检查返回的playUrl**
   - 应该是.mp3或.m4a等音频格式
   - 可以直接在浏览器中打开试听
   - 或者使用音频播放器播放

## 注意事项

⚠️ **必需参数**：`detailPageUrl` 不能为空

⚠️ **URL格式**：必须包含 `song_id` 参数，例如：`https://www.gequbao.net/search_music?song_id=440623&...`

⚠️ **超时时间**：Playwright默认30秒超时，如果网络慢可能需要更长

⚠️ **频率控制**：建议每次请求间隔2-3秒，避免对目标网站造成压力

## 快速开始

```bash
# 复制这个命令直接运行
curl -X POST http://localhost:8080/api/play-url \
  -H "Content-Type: application/json" \
  -H "X-API-Key: music-api-key-123456" \
  -d '{"detailPageUrl":"https://www.gequbao.net/search_music?song_id=440623&kwd=%E5%91%A8%E6%9D%B0%E4%BC%A6&title=%E8%AF%B4%E5%A5%BD%E7%9A%84%E5%B9%B8%E7%A6%8F%E5%91%A2&singer=%E5%91%A8%E6%9D%B0%E4%BC%A6"}'
```

如果成功，你会看到返回的JSON中包含 `playUrl` 字段，这就是可以直接播放的音频链接！