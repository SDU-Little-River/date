# 日叶清单

一款离线 Android 日程应用，支持一次性计划、每日目标、每周或每月多选日期、按天打卡和备注、截止通知。数据保存在手机本地。

[下载当前版本 APK](https://github.com/SDU-Little-River/date/raw/refs/heads/main/dist/DayLeaf.apk) · Android 8.0 及以上

使用原版 APK 更新时请直接覆盖安装。卸载会清除本地记录。

## 本地构建

安装 JDK 21、zip、Android SDK Platform 35 和 Build Tools 35.0.0。将 ANDROID_HOME 指向 SDK 目录，运行以下命令编译、测试并打包。

```bash
bash build.sh
```

脚本输出未签名 APK 的路径。如需自行签名，将 KEYSTORE 环境变量设为自己的密钥库路径，再运行脚本，按提示输入密码。不同签名无法覆盖安装。仓库不包含发布私钥。

## 版本记录

早期开发未使用 Git。以下版本按发布顺序补录，提交时间为整理时间。每次提交的 dist/DayLeaf.apk 都是当时的安装包。各版应用 Java 源码重新编译后的类文件均已与原构建产物比对。构建脚本为整理时编写的通用版本。

- **v1.0** 实现重复计划、临时日程、按日打卡、备注与截止通知
- **v1.1** 增加夜间模式、月历、回到今天和重复日期预览
- **v1.2** 增加独立闹钟、振动与周月视图滑动切换
