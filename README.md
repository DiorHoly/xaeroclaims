<p align="center"><img src="artwork/xaeroclaims-icon-256.png" width="180" alt="Xaero Claims 图标"></p>

# Xaero Claims

在 **Xaero's World Map（世界地图）** 上高亮显示 **MineColonies（殖民地）** 已认领的区块。

这是一个适用于 **Minecraft 1.20.1 / Forge** 的通用模组，不依赖特定整合包、存档或预先准备的数据。只要你的整合包或服务器使用 MineColonies 与 Xaero's World Map，就可以安装使用。

> 需要发布到 Modrinth、CurseForge、MC百科等平台？中英文概述、详细描述、标签和发布检查清单见 [PUBLISHING.md](PUBLISHING.md)。

## 特性

- **认领区块高亮**：半透明填充配合清晰边框，同一殖民地的相邻区块共享边框。
- **殖民地颜色与名称提示**：优先使用殖民地自身颜色；鼠标悬停在认领区块上会显示殖民地名称，多个殖民地共同认领同一区块时依次列出。
- **多维度支持**：主世界与模组的其他维度分别记录、分别绘制，不会串维度。
- **服务端完整同步**：服务端安装本模组后，会扫描存档中的认领数据（包括尚未加载的区域与延迟加载的认领）并同步完整快照，玩家没去过的领地也能显示。
- **客户端兜底模式**：远程服务器未安装本模组时，客户端会根据 MineColonies 已同步到本地的认领数据绘制局部范围，无需服务器改动。
- **只读展示**：只叠加地图高亮与提示，不修改世界、区块、存档或殖民地数据；不支持 Xaero 小地图色块。

## 适用环境

| 项目 | 要求 |
| --- | --- |
| Minecraft | `1.20.1` |
| 加载器 | Forge `47.x`（开发环境 `47.4.16`） |
| Java | `17` |
| 必需模组 | MineColonies `1.20.1-1.1.1197+`、Xaero's World Map `1.42.0+`、XaeroLib `1.5.0` |
| 安装位置 | **客户端必需**；服务端可选，安装后启用完整同步 |

## 安装与使用

### 单人游戏或自建服务器（推荐完整模式）

1. 将 `xaeroclaims-1.0.2.jar` 放入客户端的 `mods/` 目录。
2. 同时把同一个 JAR 放入服务端的 `mods/` 目录（单人游戏由内置服务端自动加载）。
3. 启动游戏，在殖民地附近等待数秒让 MineColonies 同步认领数据，然后按 `M` 打开 Xaero 世界地图。

### 仅客户端模式

1. 只需把 `xaeroclaims-1.0.2.jar` 放入客户端的 `mods/` 目录，服务端无需安装本模组。
2. 该模式只能显示 MineColonies 已经同步到客户端的周围认领，以及本次会话中曾加载过的认领；客户端从未收到过的远方领地无法显示。

> 如果之前装过旧版 JAR，请先删除旧文件再放入新版，避免同一个模组被重复加载。

## 从源码构建

仓库不包含第三方受版权保护的模组 JAR，也不包含构建产物。首次构建前，请把以下三个文件放到 `libs/` 目录：

```text
libs/xaeroworldmap-forge-1.20.1-1.42.0.jar
libs/minecolonies-1.20.1-1.1.1197.jar
libs/xaerolib-forge-1.20.1-1.5.0.jar
```

然后使用 Java 17 运行 Gradle Wrapper：

```bash
./gradlew clean build
```

Windows 下可使用 `gradlew.bat`。构建产物位于 `build/libs/xaeroclaims-1.0.2.jar`。

## 工作原理

- 服务端 `ClaimScanner` 扫描各维度 `region/*.mca` 中 `ForgeCaps -> minecolonies:closecolony` 的 `id`、`colonies`、`buildingsClaim`，合并 `ChunkLoadStorage` 中的延迟认领与已加载区块的实时能力，生成 `ClaimSnapshot`，按网络包上限分片发送。
- 客户端 `ClientClaimCollector` 监听 MineColonies 的 `ClientChunkUpdatedEvent` 并定期扫描已加载区块上的 `IColony.CLOSE_COLONY_CAP`（`IColonyTagCapability`），在无服务端快照时生成局部快照；服务端快照到达后以服务端为准。
- `ClaimsHighlighter` 通过 Mixin 注入 Xaero `WorldMapSession.init`，在 `HighlighterRegistry.end()` 前注册自己的 `ChunkHighlighter`。数据更新时调用 `MapWorld.clearAllCachedHighlightHashes()` 清除高亮缓存。
- Xaero 颜色格式为 `BBGGRRAA`（蓝、绿、红在前三个字节，透明度位于最低字节）。填充与边框的透明度分别为 `90` 与 `217`。

## 已知限制

- 针对 Xaero's World Map `1.42.0` 内部类编写；Xaero 大版本更新后可能需要适配 Mixin 目标。
- 远程服务器未安装本模组时，无法显示客户端从未收到过的认领数据。
- 仅支持 Xaero 全屏世界地图，不支持 Xaero 小地图色块。
- 本模组与 MineColonies、Xaero's World Map、XaeroLib 的作者无关，也未获得其背书。

## 图标

图标由本仓库的 [artwork/make_icon.py](artwork/make_icon.py) 程序化绘制：深蓝地图网格上，金色边框圈出被认领的翠绿区块，中央的皇冠定位标记代表殖民地据点。

- 模组列表图标：`src/main/resources/icon.png`（256×256，由 `mods.toml` 的 `logoFile` 引用）
- 公共平台上传：`artwork/xaeroclaims-icon-512.png`
- 母版与其他尺寸：`artwork/xaeroclaims-icon-1024.png`、`xaeroclaims-icon-256.png`、`xaeroclaims-icon-128.png`、`xaeroclaims-icon-64.png`

## 问题反馈

请通过 [GitHub Issues](https://github.com/DiorHoly/xaeroclaims/issues) 反馈，并附上游戏版本、MineColonies 与 Xaero's World Map 版本以及 `logs/latest.log`。

## 许可证

当前未选择开源许可证（`All Rights Reserved`）。第三方依赖 JAR 的版权归各自作者所有，不随本仓库分发。
