# OnePlus OPPO Wallet AOSP Compatibility

**在 AOSP 类原生 Android ROM 上运行 OPPO 钱包，并为 NFC 交通卡提供兼容支持。**

本项目以 [ceigt/nfc-wallet-compat](https://github.com/ceigt/nfc-wallet-compat) 为基础，参考并整合 [ElementMo/nfc-wallet-compat](https://github.com/ElementMo/nfc-wallet-compat) 的相关代码与技术实现。

项目目标是在缺少 ColorOS 私有框架组件的 AOSP 类原生系统上，尽可能补齐 OPPO 钱包及账号中心运行所需的兼容行为。当前已在 **一加 Ace 3（PJE110）/ PixelOS** 环境完成 OPPO 账号中心启动、OPPO 钱包启动、交通卡开卡及 NFC 刷卡验证。

> 本项目是社区兼容性实现，不是 OPPO、一加、Google、LSPosed 或交通卡发行方的官方项目。不同机型、ROM、系统版本和应用版本的兼容性不能据此保证。

## 当前状态

<details>
<summary><strong>已验证功能</strong></summary>

| 功能 | 状态 | 说明 |
| --- | --- | --- |
| OPPO Account Center | <strong>已验证</strong> | 可正常启动 |
| OPPO Wallet 5.51.5 | <strong>已验证</strong> | 可正常启动 |
| 交通卡开卡 | <strong>已验证</strong> | 已完成实际开卡（上海公共交通卡） |
| 交通卡信息读取 | <strong>已验证</strong> | 可读取已开通交通卡信息 |
| 交通卡 NFC 刷卡 | <strong>已验证</strong> | 已完成武汉公交实体读卡器测试 |
| 银行卡开卡 | <strong>已验证</strong> | 钱包内开卡流程正常；银行卡相关功能需要安装银联可信服务安全组件（UnionPay Trusted Service Manager，TSM assembly） |
| 银行卡线上支付 | <strong>已验证</strong> | 已完成线上支付测试；请通过release或可信渠道安装银联 TSM 组件 |
| 银行卡 NFC / eSE 支付 | <strong>未验证</strong> | 需要银联 TSM 组件及受支持的银行卡、设备和 eSE 支付环境；当前测试银行卡不支持 OnePlus Pay NFC，不能据此判断其他银行卡或完整 NFC 支付链路 |
| 其他机型及 ROM | <strong>未验证</strong> | 尚无足够实机测试记录 |

</details>

**测试环境**

| 项目 | 测试配置 |
| --- | --- |
| 设备 | OnePlus Ace 3，型号 `PJE110` |
| ROM | PixelOS |
| Android | Android 17（以对应测试构建为准） |
| 基础固件 | `PJE110 CN01` |
| OPPO Wallet | `com.finshell.wallet` 5.51.5 |
| OPPO Account Center | `com.oplus.account` CN_8.44.10 |
| NFC 兼容模块 | NFC Wallet Compat 0.6.2（本项目的上游基础版本） |
| Hook API | libxposed API 102 |
| 安全芯片 | 已确认设备存在 eSE1 |

以上是目前已完成测试的组合，不代表其他系统版本或更新后的应用版本同样兼容。

## 维护状态说明

本项目由个人维护者独立维护。维护者目前仍是一名学生，受学业安排及可投入时间限制，未来可能无法持续维护项目，也无法保证及时处理问题反馈、兼容性更新或 Pull Request。

欢迎社区成员提交 Issue、提供测试反馈或贡献代码。若项目长期没有更新，请理解这可能是维护者时间有限所致；使用者也应根据自身需求评估当前版本是否适合继续使用。

## 项目来源与改动

本仓库不是从零编写的独立 NFC 实现，而是在现有兼容项目基础上继续开发：

- **主要上游：** [ceigt/nfc-wallet-compat](https://github.com/ceigt/nfc-wallet-compat)，提供 NFC 路由兼容模块的基础结构和主要实现。
- **其他代码与技术参考：** [ElementMo/nfc-wallet-compat](https://github.com/ElementMo/nfc-wallet-compat)。
- **本项目新增适配：** 针对 OPPO Account Center 与 OPPO Wallet 在 AOSP 类原生系统上的运行问题，增加兼容处理和调试修复。

具体文件的来源、许可证及版权归属以对应源文件头、上游许可证为准。不要将上游作者的代码误认为本项目原创代码。

## 使用未修改上游项目时遇到的问题

以下记录的是维护者在 **OnePlus Ace 3（PJE110）/ PixelOS / Android 17** 测试环境中，直接使用未经本项目修改的上游 `ceigt/nfc-wallet-compat` 时遇到的实际问题。它们是特定设备、ROM 和应用版本组合下的测试记录，不代表所有用户都会遇到相同故障，也不应理解为上游项目在所有环境中都存在缺陷。

1. **OPPO Account Center 启动即崩溃。** 排查日志和反编译结果后，发现账号中心调用了 AOSP 不提供的 ColorOS 私有类 `com.oplus.os.OplusBuild`，相关调用触发 `NoClassDefFoundError`，导致账号中心无法正常启动。
2. **OPPO Wallet 启动阶段卡住并出现 ANR。** 对钱包启动日志及 ANR trace 进行分析后，定位到隐藏 API 异常统计回调发生递归调用的问题，影响主线程完成启动流程。

针对上述问题，本项目分别加入了 `AccountCompat` 和 `StatisticRecursionCompat` 兼容处理。修复仅针对当前已定位的调用路径和故障现象；应用版本、系统版本或 ROM 变化后，仍可能出现其他兼容性问题。

## 主要兼容处理

### 1. OPPO Account Center：缺失的 OplusBuild

部分 OPPO Account Center 代码会调用 ColorOS 私有类：

```text
com.oplus.os.OplusBuild
```

该类并非标准 AOSP Android Framework 的一部分。在缺少该类的 ROM 上，相关调用可能导致 `NoClassDefFoundError`，使账号中心无法正常启动。

本项目的 `AccountCompat` 对已确认的调用位置进行兼容处理：当目标 ColorOS 类或方法不可用时，为相关导航栏/引导判断提供安全的默认返回值，避免账号中心因该私有接口缺失而直接崩溃。

该处理不是向系统全局伪造完整的 ColorOS Framework，也不意味着所有依赖 ColorOS 私有 API 的功能均已实现。

### 2. OPPO Wallet：隐藏 API 异常统计递归

调试中发现，钱包在调用缺失的厂商接口时，异常回调可能再次进入钱包统计流程，形成重复递归调用，最终导致主线程无法正常完成首帧绘制。

`StatisticRecursionCompat` 针对已确认的异常统计回调增加保护，避免同一隐藏 API 异常在统计管线中反复触发递归。

该兼容措施用于阻止已知递归故障，并不等同于补齐缺失的厂商 API。日志中仍可能出现某些厂商接口不可用的提示；其他未识别的异常不会被一概忽略。

### 3. NFC / eSE 交通卡兼容

NFC 路由适配部分继承自上游 NFC Wallet Compat。其目标是在经过设备、应用身份和系统接口检查后，让兼容的钱包交通卡请求能够使用设备内置 eSE。

相关实现包含设备与接口检查、AID 路由处理、eSE 终端选择及冲突保护。此类操作与 ROM 的 NFC Service、Secure Element HAL、厂商 NFC 扩展和 SELinux 策略有关，因此不能简单视为纯 APK 层功能。

**银行卡功能依赖项：** 使用钱包的银行卡相关功能前，需要下载并安装银联可信服务安全组件（**UnionPay Trusted Service Manager，TSM assembly**）。该组件用于银行卡相关的可信服务管理；是否能够开通或使用银行卡 NFC 支付，还取决于银行卡、设备型号、eSE、系统厂商服务及发卡行支持情况。安装 TSM 组件本身不代表银行卡 NFC 支付已经可用或已通过本项目验证。

**交通卡刷卡成功不代表银行卡 NFC 支付或所有 eSE 用例都已验证。**

## 安装与使用

### 前置条件

- 已解锁并正确配置设备所需的 Root 环境。
- 已安装与当前系统兼容、支持现代 libxposed API 102 的 LSPosed 环境。
- 设备具有可用的 NFC 硬件及内置 eSE；本项目当前测试设备为 eSE1。
- 使用与当前适配版本相符的 OPPO Wallet 和 OPPO Account Center。
- 请先确认设备和 ROM 具备必要的 NFC / Secure Element 服务。

本项目不提供 Bootloader 解锁、刷机、Root 安装或设备救援教程。请在理解风险后自行操作，并提前备份重要数据。

### 安装步骤

1. 安装匹配版本的 OPPO Account Center 与 OPPO Wallet。
2. 安装本项目构建的兼容模块 APK。
3. 在 LSPosed 管理器中启用本模块。
4. 检查模块作用域，仅启用项目明确要求的目标进程。若当前版本沿用上游固定作用域，应以源码中的 `META-INF/xposed/scope.list` 为准，不要自行添加不相关系统进程。
5. 停用其他可能同时修改钱包 NFC 路由的兼容模块，避免重复 Hook 或路由冲突。
6. 重启设备，使模块作用域及 Hook 生效。
7. 打开系统 NFC，并按系统及钱包要求设置默认 NFC 付款应用。
8. 打开 OPPO Wallet，按交通卡发行方提供的流程开卡、充值和使用。

模块不会替用户登录账号、开卡、充值或完成付款。账号密码、短信验证码、支付密码及卡片信息不要提交到 Issue 或日志中。

## 当前已知问题

### 双击电源键无法进入刷卡界面

目前在 AOSP/PixelOS 环境下，双击电源键无法唤起 OPPO Wallet 的刷卡界面。初步判断是 OPPO Wallet 依赖 ColorOS/OPPO 定制的系统快捷启动或电源键手势接口，而当前 AOSP 系统对应接口行为与 ColorOS 不一致。

该问题尚未修复，当前兼容层也未实现这部分系统快捷启动接口的完整适配。因此，不能将双击电源键刷卡作为已支持功能。钱包内交通卡及 NFC 刷卡功能已验证成功，与通过电源键手势唤起刷卡界面是两个独立功能。

但是，你可以通过按键映射，将双击电源键映射至activity（com.nearme.wallet.nfc.ui.NfcConsumeActivity）以解决。

### 部分 AOSP ROM 上银行卡指纹支付异常

在部分 AOSP ROM 的测试环境中，银行卡支付可能无法正常完成指纹验证。具体表现为：支付过程中反复要求验证指纹，重复多次仍无法通过，最终只能改用支付密码完成验证。

目前尚未确认这是 OPPO Wallet 与 AOSP 生物识别接口的兼容问题、ROM 对指纹认证流程的实现差异，还是钱包及银联可信服务安全组件之间的交互问题。因此，这一现象目前作为已知兼容性问题记录，尚无通用修复方案，也不能据此判断所有 AOSP ROM 都会出现该问题。

如果遇到此问题，可暂时使用钱包提供的密码验证方式完成支付；请勿通过降低账户安全设置来规避验证。

## 已知限制与注意事项

- 当前验证集中在 OnePlus Ace 3 PJE110、PixelOS 和指定版本的 OPPO 应用。
- ColorOS 私有 API 并未被完整实现；某些页面、服务或后台功能仍可能无法使用。
- 钱包或账号中心升级后，类名、方法签名、混淆结果和调用流程可能变化，需要重新分析和适配。
- 交通卡功能依赖系统 NFC 路由、eSE、厂商服务和发行方后台。某一张交通卡成功，不代表所有城市或所有卡种均受支持。
- 银行卡相关功能需要安装银联可信服务安全组件（**UnionPay Trusted Service Manager，TSM assembly**）；请通过release或可信的官方渠道获取组件，不要使用来源不明的安装包。
- 银行卡 NFC / eSE 支付目前标记为**未验证**。即使已安装银联 TSM 组件且线上支付正常，也不能证明 NFC 支付链路正常。
- 默认 NFC 付款应用、锁屏/熄屏策略以及不同 NFC 终端可能影响实际刷卡体验。
- 不要同时启用多个会修改相同钱包或 NFC 路由的模块。
- 请勿为了测试而分享真实账号凭据、银行卡完整卡号、验证码、IMEI、eSE 标识或交易凭据。

## 更新、停用与故障排查

- 更新模块后，按照版本说明重新检查 LSPosed 作用域，并在需要时重启设备。
- 出现启动崩溃时，先确认 Wallet 和 Account Center 的版本、模块版本及 LSPosed 是否匹配。
- 如果问题发生在更新模块后，可在 LSPosed 中停用本模块并重启，以判断问题是否由 Hook 引起。
- 不建议在未备份的情况下清除钱包或账号中心的数据；清除数据可能影响本地状态，需要重新登录或按官方流程恢复。
- 不要同时安装或启用不同来源的兼容模块版本进行排查。

提交问题时，请提供：

- 设备型号、ROM 名称及构建版本；
- Android 版本与安全补丁信息；
- OPPO Wallet、OPPO Account Center 和模块版本；
- LSPosed 版本及 API 环境；
- 故障发生的步骤、时间和复现频率；
- 与故障相关的精简日志。

分享日志前，请删除账号、卡号、令牌、验证码、IMEI、交易信息及其他个人数据。

## 源码构建

本项目基于上游 NFC Wallet Compat 的构建系统。若仓库保留上游构建脚本，请优先使用仓库内的 `test.ps1` 和 `build.ps1`，不要直接套用其他分支的构建参数。

### 构建环境

上游 0.6.2 构建流程使用的环境包括：

- JDK 17；
- Android SDK Platform 36；
- Android SDK Build Tools 36.0.0；
- Python 3（APK 结构检查）；
- Node.js（网页回退相关隔离测试）。

如果当前分支升级了 Android SDK、Gradle 或依赖版本，请以仓库的构建配置和 CI 工作流为准。

### Windows / PowerShell 示例

```powershell
$sdk = 'C:\Android\Sdk'
$java = 'C:\Java\jdk-17\bin'

# 运行项目测试
.\test.ps1 -AndroidSdk $sdk -JavaBin $java

# 使用自己的签名密钥构建
.\build.ps1 `
  -AndroidSdk $sdk `
  -JavaBin $java `
  -SigningKey 'C:\Signing\oppo-wallet-compat.p12' `
  -PasswordFile 'C:\Signing\store-password.txt' `
  -KeyAlias 'oppo-wallet-compat' `
  -OutputApk '.\oppo-wallet-aosp-compat.apk'

# 检查生成的 APK
python .\verify-apk.py .\oppo-wallet-aosp-compat.apk
```

如需生成未签名 APK（仅当当前分支脚本支持该参数时）：

```powershell
.\build.ps1 -Unsigned `
  -AndroidSdk $sdk `
  -JavaBin $java `
  -OutputApk '.\oppo-wallet-aosp-compat-unsigned.apk'
```

签名密钥和密码文件必须由维护者自行准备，并保存在仓库之外。不要将发布签名私钥、密码或密钥库提交到 GitHub。自行签名的 APK 不能保证与其他签名版本直接覆盖安装。

### 目录结构

以下为上游项目常见目录说明，实际目录以当前仓库为准：

```text
src/nfc/wallet/compat/       模块入口与兼容实现
tests/nfc/wallet/compat/     自动化测试
META-INF/xposed/             libxposed 入口、配置与作用域
res/                         Android 资源
lib/                         编译依赖、校验信息与第三方许可
build.ps1                    Windows 构建脚本
test.ps1                     自动测试脚本
verify-apk.py                APK 元数据及依赖检查
```

## 许可证与第三方声明

本项目仓库的许可证和第三方代码适用范围以根目录 `LICENSE`、`NOTICE`及各源文件版权头为准。

- 上游基础项目：[ceigt/nfc-wallet-compat](https://github.com/ceigt/nfc-wallet-compat)。
- 其他代码与技术参考：[ElementMo/nfc-wallet-compat](https://github.com/ElementMo/nfc-wallet-compat)。
- 项目包含的 libxposed API 编译依赖及其许可信息应按 `lib/` 中随附的许可证文件和元数据保留。
- OPPO Wallet、OPPO Account Center、系统组件、交通卡及相关商标归各自权利人所有。它们不因本项目而转为开源，也不受本项目许可证重新授权。

**AI 辅助说明：** 本项目开发、调试分析及文档编写过程中使用了 ChatGPT（OpenAI）作为辅助工具。代码审查、测试、集成和发布由项目维护者负责。ChatGPT 不属于本项目作者或版权持有人。

## 免责声明

本项目按现状提供，仅用于兼容性研究、开发和测试。使用者应遵守当地法律法规、设备厂商条款、银行及交通卡发行方规则。项目维护者不对设备故障、数据丢失、账号异常、支付失败或第三方服务变更承担保证责任。

请勿将本项目用于绕过支付安全机制、伪造交易或未经授权访问他人账户及设备。
