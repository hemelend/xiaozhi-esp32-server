# Configure sources for the `get_news_from_newsnow` plugin

## Overview

The `get_news_from_newsnow` plugin lets you configure news sources through the web interface without changing code. You can set different sources for each agent in the Smart Console.

## Configure Mode

### 1. Configure in the web interface (recommended)

1. Sign in to the Smart Console.
2. Open **Agent Configuration** and select the agent to configure.
3. Click **Edit Functions**.
4. Find the `newsnow` news plugin in the parameter settings.
5. In **News Source Configuration**, enter the source names separated by semicolons.

### 2. Configure in a file

Set the sources in `config.yaml`:

```yaml
plugins:
  get_news_from_newsnow:
    url: "https://newsnow.busiyi.world/api/s?id="
    news_sources: "澎湃新闻;百度热搜;财联社;微博;抖音"
```

## News Source Configuration Format

Separate source names with semicolons. Use the exact names supported by the plugin:

```
SourceName1;SourceName2;SourceName3
```

The configuration values below use the original Chinese source names because the plugin requires exact matches.

### Configure Example

```
澎湃新闻;百度热搜;财联社;微博;抖音;知乎;36氪
```

## Sources of information supported

The plugin supports the following sources:

- The Paper (`澎湃新闻`)
- Baidu Hot Search (`百度热搜`)
- Cailian Press (`财联社`)
- Weibo (`微博`)
- Douyin (`抖音`)
- Zhihu (`知乎`)
- 36Kr (`36氪`)
- Wallstreetcn (`华尔街见闻`)
- IT Home (`IT之家`)
- Toutiao (`今日头条`)
- Hupu (`虎扑`)
- Bilibili (`哔哩哔哩`)
- Kuaishou (`快手`)
- Xueqiu (`雪球`)
- Gelonghui (`格隆汇`)
- Fabu Finance (`法布财经`)
- Jin10 (`金十数据`)
- Nowcoder (`牛客`)
- SSPAI (`少数派`)
- Juejin (`稀土掘金`)
- ifeng (`凤凰网`)
- Chongbuluo (`虫部落`)
- Lianhe Zaobao (`联合早报`)
- Coolapk (`酷安`)
- Vision Forum (`远景论坛`)
- Reference News (`参考消息`)
- Sputnik News (`卫星通讯社`)
- Baidu Tieba (`百度贴吧`)
- Kaopu News (`靠谱新闻`)
- And more.

## Default Configuration

If no sources are configured, the plugin uses:

```
澎湃新闻;百度热搜;财联社
```

## Description of use

1. **Configure sources:** Set the source names in the web interface or configuration file, separated by semicolons.
2. **Call the plugin:** Ask for the news or current information.
3. **Choose a source:** You can request a particular source, such as Baidu Hot Search.
4. **Get details:** Ask for more information about a news item.

## Rationale

1. The plugin accepts a source name, such as `澎湃新闻`.
2. It maps the configured name to the corresponding internal source ID, such as `thepaper`.
3. It uses that ID to request news from the API.
4. It returns the news to the user.

## Attention

1. Source names must exactly match those defined in `CHANNEL_MAP`.
2. Restart the service or reload the configuration after making changes.
3. If a source name is invalid, the plugin uses the default sources.
4. Separate sources with an English semicolon (`;`), not a full-width Chinese semicolon (`；`).