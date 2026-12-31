# libs 目录：仅用于本机构建

本仓库**不包含任何第三方模组的 JAR 或源码**。`libs/` 里除本说明文件外的内容都会被 `.gitignore` 忽略，请不要把第三方模组文件提交到 GitHub。

要从源码构建，请从各项目的官方发布页下载对应版本，按下面的文件名放入本目录：

| 放入 `libs/` 的文件名 | 项目 | 说明 |
|---|---|---|
| `projecte-1.21.1-pe1.1.0.jar` | [ProjectE](https://github.com/sinkillerj/ProjectE/releases) | 必需；EMC 钱包与卡莱恩能量之星 API |
| `curios-neoforge-9.6.1+1.21.1.jar` | [Curios API](https://modrinth.com/mod/curios) | 必需；Curios 饰品槽 API |
| `enchantinginfuser-neoforge-21.1.4+1.21.1.jar` | [Enchanting Infuser](https://modrinth.com/mod/enchanting-infuser) | 必需；附魔灌注台适配 |
| `puzzleslib-neoforge-21.1.66+1.21.1.jar` | [Puzzles Lib](https://modrinth.com/mod/puzzles-lib) | 必需；Enchanting Infuser 的前置库 |
| `onekeyminer-neoforge-1.7.0+1.21.1.jar` | [OneKeyMiner](https://github.com/RaFoodin/OneKeyMiner/releases) | 编译时可选的连锁兼容适配需要它 |

如果下载到的文件名不同，请按上表重命名，因为 `build.gradle` 按文件名引用。

## 说明

- `OneKeyMinerCompat.java` 和 `HarvestChains.java` 等联动代码是**本模组自己编写的源码**，属于本仓库的一部分。这里只排除了 OneKeyMiner 模组本身的 JAR，并没有删除本模组的联动功能。
- ProjectEX Arcanum 当前不是本模组的编译依赖或运行必需依赖，因此没有列入上面的构建清单。需要测试它与本模组共存时，可自行把它放进开发运行目录，不要提交到本仓库。
- 第三方模组仍受各自许可协议约束。不要把这些 JAR 添加到 Git、GitHub Release 或源码压缩包中。
