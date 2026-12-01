# Bill Cue — Google Drive 配置

当前实现使用 Google AuthorizationClient 22.0.0 和 Drive REST v3，仅申请 `https://www.googleapis.com/auth/drive.appdata`。没有开发者中转服务器，不在本地保存访问令牌。

## 1. Google Cloud 项目

1. 创建或选择项目，启用 **Google Drive API**。
2. 在 **Google Auth Platform** 配置 Branding、Audience、Data Access。
3. 填写开发者联系邮箱和实际隐私政策 URL。个人开发者对外发行通常选择 External；Testing 阶段将用于验证的 Google 账号加入测试用户。
4. 添加 `drive.appdata` scope。Bill Cue 只操作自己的应用数据文件夹；该文件夹不在普通 Drive 文件列表中显示。

## 2. 创建 Android OAuth 客户端

分别为以下安装包创建 Android 类型客户端，填写包名和对应签名证书 SHA-1：

| 安装包 | Package name | 证书 |
| --- | --- | --- |
| 本地 Debug | `com.delivery.bill.cue` | 本机 debug 证书 |
| 隔离 QA | `com.delivery.bill.cue.qa` | 本机 debug 证书 |
| Google Play 正式版 | `com.delivery.bill.cue` | Play App Signing 应用签名证书 |

本机当前 Debug / QA SHA-1：

```
1E:AE:42:14:F8:78:63:12:62:84:14:C9:B3:C0:66:EC:04:35:8E:C2
```

证书重新生成后需要更新客户端。可运行：

```
./gradlew :app:signingReport
```

正式版请使用 Play Console 的 **App integrity / App signing** 中“应用签名密钥证书”SHA-1，不能只配置上传密钥的指纹。直接分发自行签名 APK 时另行登记它的签名证书。

这个纯 Android 授权流程不需要把 OAuth 客户端密钥或服务账号密钥打包进 App，也不需要 Web OAuth client secret。不要将私钥交给 App。

## 3. 真机验收

使用带 Google Play services 的模拟器或 Android 设备：

1. Settings → Google Drive sync → Connect Google Drive，完成真实 Google 授权。
2. 首次 Sync now，确认显示上次同步时间。
3. 使用第二台设备（正确配置包名及证书）连接同一账号，审阅云端副本并恢复。
4. 两台设备分别修改，确认出现冲突选择；取消不能覆盖数据。
5. 测试离线、取消授权、撤销权限、断开连接和重新连接。
6. 图片、自定义模板、账期记录、通知和语言／货币／显示／默认提醒时间均应在恢复后保留。

OAuth 尚未配置前，授权失败会显示错误；这不是演示登录，也不会显示虚假的同步成功。

## 数据一致性

- 备份经过完整校验才可上传／恢复；总大小上限 20 MiB，每类记录最多 10,000 条。
- 上传更新带 ETag 条件；本机变化、远端变化或版本冲突不会静默覆盖。
- 同时首次同步可能产生多个同名文件；检测到多个副本后，App 显式列出备份供查看恢复，不自动选择最新或删除其他副本。重复副本保留，后续同步会继续要求审阅。
- CSV 仅导出／恢复项目文本与金额，不包含图标、模板或费用历史。CSV 恢复会合并去重且关闭导入提醒。
- 断开连接与删除本机数据均保留云端副本。
- 操作期间取消网络请求与 Google API 错误不会宣称成功。

## 上架前

现有公开隐私政策原文描述了旧版本完全本地运行的行为。发布云同步版本前应更新该文档和 Play Data safety，反映可选 Google 授权、账号邮箱（若 Google 返回）、Drive 备份内容、Google 的处理、保留与断开方式。应用内政策链接保留原地址。

Release 仍需要现有签名配置指向的 `app/bill_cue.jks`。本次没有生成或替换发布签名身份。

官方参考：
- https://developer.android.com/identity/authorization
- https://developers.google.com/workspace/drive/api/guides/appdata
