# IntoVey

简体中文 · [English](README.en.md)

一个安卓上的 AI 聊天客户端。多个角色、多个对话、可换背景，所有数据留在你自己的手机里。

没有服务器，没有账号，没有云端同步。你填自己的 API Key，接任何 OpenAI 兼容的接口。

> 目前界面只支持中文。

**先把话说在前面**：这个项目是做着玩的。功能上肯定比不上 [Kelivo](https://github.com/Chevey339/kelivo)、NextChat 这类成熟的客户端，代码也是随手写出来的，没有经过长期打磨和大量用户检验。它能用、作者自己在用，但请把它当成一个个人工具，而不是可以直接依赖的产品。

如果是找一个长期使用、功能齐全的客户端，建议先看看那些成熟的开源项目；如果对「角色扮演 + 本地存储 + 能随时改」这个组合感兴趣，可以拿它当个起点。

---

## 它有什么

**角色与对话**

每个「人设」有自己的人格提示词、头像和聊天背景，下面可以挂很多个对话。抽屉里是「人设 → 对话」两层树。

**模型接入**

填一个供应商（地址 + 密钥），下面可以挂多个模型，便宜的贵的放一起。内置 18 个常用供应商模板；可以调 `/models` 自动检测有哪些模型。每个对话能单独指定用哪个模型。

**思考档位**

五档：关闭 / 自动 / 低 / 中 / 高。开启之后，回复上方会出现一张「深度思考」卡片，写明想了几秒，点开能看它想了什么。

**记忆压缩**

聊久了上下文会溢出，可以把早期内容压成摘要。摘要可以存多份、随时切回；可以设置保留最近几轮不压。

**灵感回复**

聊天卡壳的时候，不用自己想下一句该说什么。

输入框左边的灯泡点一下，会给出三条建议：

- 点文字 → 直接发送
- 点铅笔 → 放进输入框，改完再发
- 点换一批 → 重新生成三条
- 点叉或点上方空白 → 关掉（生成到一半也能取消）

建议是按你说话的立场给的，不是替对方回答。

**搬家**

- 自己打包备份（角色、对话、消息、头像背景），可选合并或覆盖恢复
- 可以直接导入 [Kelivo](https://github.com/Chevey339/kelivo) 的备份包

**其它**

消息可复制、重发、编辑、删除，长按多选批量删；能搜索当前对话；深浅两套主题、五档字号；按压缩放、入场动画这些都有。

---

## 装

到 [Releases](../../releases) 下载最新的 `IntoVey-x.y-release.apk`，传到手机上装。

最低安卓 8.0（API 26）。

签名是固定的，新版本可以直接覆盖安装，聊天记录不会丢。

---

## 自己编

需要 JDK 17 和 Android SDK（compileSdk 35、buildTools 36.0.0）。

```bash
./gradlew :app:assembleRelease
```

产物在 `app/build/outputs/apk/release/`。

**签名**：仓库不带证书。把 `keystore.properties` 放在项目根目录，写四行：

```
storeFile=keys/your.jks
storePassword=...
keyAlias=...
keyPassword=...
```

没有这个文件也能编译，只是产物不签名。

---

## 数据放在哪

全部在应用私有目录里，卸载即删除，不经过任何服务器：

```
settings.json            角色、供应商、模型、主题等配置
conversations.json       对话列表
conv/<id>-messages.json  每个对话的消息
conv/<id>-summaries.json 压缩摘要
images/                  头像与背景的副本
```

API Key 就存在 `settings.json` 里（明文）。**所以备份包里也有 Key，发给别人之前记得注意。**

---

## 隐私

- 不收集任何统计，不联网校验，没有第三方 SDK
- 唯一的外网请求就是你配置的那个模型接口
- 聊天内容只存在本机，作者看不到

---

## 设计参考

界面和交互上参考过一些主流聊天客户端的做法（比如多角色抽屉、消息工具条、灵感回复这类常见形态）。

代码、图标和所有美术资源都是自己写的，没有复制任何项目的源码或素材。

数据互通方面，可以读取 [Kelivo](https://github.com/Chevey339/kelivo) 的备份包，通过解析它的数据格式实现。

---

## 许可证

MIT，见 [LICENSE](LICENSE)。

---

## 第三方

- [Jetpack Compose](https://developer.android.com/jetpack/compose) / AndroidX — Apache-2.0
- [OkHttp](https://square.github.io/okhttp/) — Apache-2.0
- [kotlinx.serialization](https://github.com/Kotlin/kotlinx.serialization) — Apache-2.0
- [Kotlin](https://kotlinlang.org/) — Apache-2.0

图标是自己画的矢量图，没有使用任何第三方素材。
