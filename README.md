<p align="center">
  <img src="docs/banner.png" alt="日怪 / Day Monster" width="100%">
</p>

<p align="center">
  <b>用颜色收留日子。</b><br>
  把拉屎、喝奶茶、健身、熬夜……这些不值得解释的小事，圈进一本自己的日历。
</p>

<p align="center">
  <a href="release/riguai-v1.3.3.apk"><b>⬇ 下载 APK</b></a>
  &nbsp;·&nbsp;
  <a href="#功能">功能</a>
  &nbsp;·&nbsp;
  <a href="#本地构建">本地构建</a>
  &nbsp;·&nbsp;
  <a href="#更新日志">更新日志</a>
</p>

<p align="center">
  <img alt="Version" src="https://img.shields.io/badge/version-1.3.3-C9F45C?style=flat-square">
  <img alt="Android" src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=flat-square&logo=android&logoColor=white">
  <img alt="Java" src="https://img.shields.io/badge/Java-17-orange?style=flat-square">
  <img alt="Permissions" src="https://img.shields.io/badge/permissions-0-17141B?style=flat-square">
</p>

---

## 这是什么

**日怪** 是一个本地优先的安卓日历记录 App。

默认住客是 💩「拉屎」。你也可以添加自己的事件，给每个事件分配一种颜色。只要某天记录过，日期就会在月历里变成一个彩色圆；同一天有多个事件时，圆会被切成多块颜色。

同一天可以记录很多次。拉肚子拉了三回，就点三下；日历圆的右上角会显示当天总次数。

> 它不是健康建议，也不负责医学诊断。它只是一本带颜色的、不太正经的日常账本。

## 功能

### 日历

- 标准的月历布局，**周一为每周第一天**，日期和星期真实对应
- 支持左右滑动翻月、按钮翻月、回到今天
- 有记录的日期：事件色铺满圆，日期文字变白
- 同一天多个事件：彩色圆按事件数量切成披萨块
- 当天总次数大于 1 时，圆右上角显示次数角标（超过 9 显示 `9+`）

### 记录

- **点一下事件 = +1**
- **长按事件 = −1**
- 胶囊直接显示当天次数，例如 `💩 拉屎 ×3`
- 日历下方可以补记过去的日期，也可以提前圈未来
- 第一次记录有彩纸动画和触感反馈

### 自定义事件

- 默认事件：💩 拉屎
- 名称、emoji、颜色都可自定义，最多 12 个事件
- 14 色自绘取色器，选中颜色顶部预览实时变化
- 支持编辑和删除；删除事件会一并删除它的所有记录

### 隐藏事件

- 连续点左上角 logo 五次，打开隐藏栏
- 第一次进入需要设置六位数字密码，之后每次进入都要验证
- 隐藏栏里可以把任意事件移入 / 移出
- **隐藏开 / 关**：
  - 开：隐藏事件会出现在日历、事件胶囊、事件簿、全览和分享战报里
  - 关：所有公开界面都看不到隐藏事件，但记录仍然保留
- 密码以加盐 SHA-256 形式保存在本机，不存明文

### 全览与统计

每个事件同时显示：

- **本月次数**
- **今年次数**

以及：

- 本月 / 今年总记录次数
- 有记录的不同天数、出勤率
- 年度最长连续记录
- 最常出勤的星期
- 单日最多记录
- 月度 / 年度「称号」
- 十二个月节奏柱状图

次数按实际发生次数统计；「有记录天数」按不同日期统计，所以会出现「本月 12 次 · 6 天有痕迹」这样的组合。

### 一些不太正经的小东西

- 每天轮换一句「今日怪话」
- 月度小报：直接看这个月留下了多少痕迹
- 年度称号：从「空白观察员」到「人形打卡机」
- 分享战报：把本月 / 今年数据生成一张和全览页同款的长图，直接发给朋友

## 安装

**要求：Android 8.0（API 26）及以上。**

- 直接下载：[GitHub Releases](https://github.com/liang-2008/Event-Data/releases)
- 仓库内文件：[riguai-v1.3.3.apk](release/riguai-v1.3.3.apk)

通过 adb 安装：

```bash
adb install -r "riguai-v1.3.3.apk"
```

不需要授予任何权限。

> 从旧版本覆盖安装会保留旧数据。旧记录在数据库升级后默认计为 1 次；旧事件默认都在明面上。

## 使用

1. 打开 App，默认会看到今天的日历和位于下方的「拉屎」事件。
2. 点一下事件胶囊：记录一次；再点一下：再记一次。
3. 长按事件胶囊：撤销一次。
4. 点日历上的任意日期，可以查看或补记那一天。
5. 右上角「事件」：添加你的自定义怪事件。
6. 右上角「全览」：看本月 / 今年的全部统计。
7. 连点左上角 logo 五次：验证六位密码，进入隐藏栏。

## 数据与隐私

- 所有数据只保存在本机 SQLite（`riguai.db`）
- **不联网、不申请任何权限、不上传数据**
- 没有账号系统，没有云同步
- 卸载 App 或清除应用数据会删除记录；如果系统开启了自动备份，卸载重装可能由系统恢复数据
- 隐藏栏是**界面级隐藏**，不会加密数据库；忘记六位密码时只能清除应用数据后重设

## 技术实现

- 纯 **Java 17** + Android 原生 View，没有 AndroidX、Compose、Kotlin 或第三方运行库
- 单 Activity，全部界面按需构建
- 月历和取色器均为自绘 `Canvas` View
- SQLiteOpenHelper 管理事件与记录；数据库 schema v3 增加隐藏事件标记
- 无网络权限，无第三方统计分析
- APK 约 236 KB

### 数据结构

```sql
events (
  _id, name, emoji, color, hidden, sort_order, created_at
)

records (
  event_id, date, count,
  PRIMARY KEY(event_id, date)
)
```

## 本地构建

环境要求：

- JDK 17 或更高
- Android SDK Platform 34
- Android SDK Build-Tools 34.0.0

```bash
git clone https://github.com/liang-2008/Event-Data.git
cd Event-Data

# 在项目根目录创建 local.properties，写入你的 SDK 路径（Windows 示例）
# sdk.dir=C:\\Users\\you\\AppData\\Local\\Android\\Sdk

./gradlew assembleDebug
```

Windows：

```bat
gradlew.bat assembleDebug
```

生成的 APK：

```text
app/build/outputs/apk/debug/app-debug.apk
```

也可以直接双击 / 运行：

```bat
build.cmd
```

### 打 Release 包

项目不会提交任何签名证书。请复制模板并填入自己的签名信息：

```bash
cp keystore.properties.example keystore.properties
```

`keystore.properties`：

```properties
storeFile=release.keystore
storePassword=your-store-password
keyAlias=your-key-alias
keyPassword=your-key-password
```

然后：

```bash
./gradlew assembleRelease
```

`keystore.properties`、`*.keystore`、`*.jks` 和 `local.properties` 都已被 `.gitignore` 排除。

## 项目结构

```text
app/src/main/java/com/event/clock/
├── MainActivity.java               主页面、记录交互、月度小报
├── data/
│   ├── AppDatabase.java            SQLite：events + records
│   ├── Event.java                  事件模型
│   ├── EventVisibility.java        隐藏事件的公开可见性判断
│   ├── HiddenPrefs.java            隐藏开关与加盐密码哈希
│   ├── RecordEntry.java            带次数的日期记录
│   └── StatsReport.java            月/年统计、连续记录、年度称号、分享文案
├── share/
│   └── ShareFileProvider.java      只读缓存文件 Provider，用于分享战报图片
└── ui/
    ├── CalendarView.java            自绘月历、彩色圆 / 披萨圆、次数角标
    ├── ColorPickerView.java         自绘取色器
    ├── ConfettiView.java            记录成功的彩纸粒子
    ├── FlowLayout.java              自动换行胶囊布局
    ├── OverviewSheet.java           全览面板、战报长图生成与分享
    ├── EventManagerSheet.java       事件簿
    ├── HiddenEventsSheet.java       隐藏栏、隐藏开关、移入 / 移出
    ├── EventEditorDialog.java       新建 / 编辑事件
    ├── PinGateDialog.java           六位数字密码验证 / 设置
    ├── ConfirmDialog.java           确认弹窗
    └── Ui.java                     颜色、字体、圆角、Ripple 等 UI 工具
```

## 已知边界

- 日历按系统当前日期生成，**不读取系统日历中的其他日程**，也不需要日历权限
- 没有云同步和多设备同步
- 没有通知提醒
- 当前没有适配平板 / 横屏（界面锁竖屏）

## 更新日志

### v1.3.3

- 修复分享战报长图中事件次数数字整体消失的问题
- 原因是次数标签使用单行横向滚动模式，离屏生成长图时无法正常绘制；改为最多一行显示

### v1.3.2

- 继续检查所有数字展示：全览事件次数按实际位数自动撑开，三位数以上也不会截断
- 年度节奏柱状图的峰值标签会自动缩小字号，数字变长也不会和相邻月份重叠

### v1.3.1

- 修复全览和分享战报长图中两位数次数被截断的问题（例如 22 只显示成 2）
- 数字列现在会按实际位数自动撑开，并强制单行显示

### v1.3.0

- 新增隐藏栏：连续点左上角 logo 五次，并用六位数字密码进入
- 支持把事件移入 / 移出隐藏栏；新增「隐藏开/关」全局开关
- 开关关闭时，隐藏事件从日历、事件胶囊、事件簿、全览和分享长图中完全消失
- 隐藏事件记录仍保留在本机，重新打开开关即可恢复展示
- 数据库升级到 v3，旧事件默认都在明面上，旧记录不受影响
- 隐藏栏内可以修改六位密码

### v1.2.0

- 「分享战报」从纯文本升级为一张全览页同款长图（1080px 宽 PNG）
- 战报长图底部加入项目仓库地址，方便朋友顺着网线找过来
- 新建事件的名字提示和「灵感」列表移除容易社死的示例词
- 新增只读 `ShareFileProvider`，分享图片不需要申请存储权限

### v1.1.0

- 支持同一天同一事件记录多次
- 事件胶囊显示次数，日历圆显示当天总次数角标
- 全览、月度小报、分享战报统一改为按实际次数统计
- 数据库升级到 v2，旧记录自动保留并计为 1 次
- 重做颜色选择器，修复颜色无法选择、始终停留在紫色的 bug
- 新增自绘取色器、GitHub README 和仓库准备

### v1.0.0

- 初版：默认拉屎事件、自定义事件与颜色、标准月历、全览、怪话、分享战报

## License

本仓库目前未附带开源许可证。代码仅供学习与个人使用；如需商用或二次分发，请先联系作者。

---

<p align="center">
  <sub>日怪 · DAY MONSTER · 记录即存在</sub>
</p>
