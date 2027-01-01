# Xaero Claims 发布资料

本文件提供可直接复制到 Modrinth、CurseForge、MC百科等公共平台的中英文文案与填写建议。

## 基本信息

| 字段 | 建议填写 |
| --- | --- |
| 模组名称 | `Xaero Claims` |
| Mod ID / Slug | `xaeroclaims` |
| 当前版本 | `1.0.2` |
| 适用游戏版本 | Minecraft `1.20.1` |
| 加载器 | Forge `47.x` |
| 运行环境 | 客户端必需；服务端可选（推荐安装以启用完整同步） |
| 必需依赖 | MineColonies `1.20.1-1.1.1197+`、Xaero's World Map `1.42.0+`、XaeroLib `1.5.0` |
| 源码仓库 | <https://github.com/DiorHoly/xaeroclaims> |
| 问题反馈 | <https://github.com/DiorHoly/xaeroclaims/issues> |
| 图标资源 | `artwork/xaeroclaims-icon-512.png`（平台上传）；`src/main/resources/icon.png`（模组内） |
| 许可证 | 当前为 `All Rights Reserved`（如计划开源，请先在仓库添加许可证文件并同步修改平台选项） |

## 一句话概述

**中文：**

> 在 Xaero's World Map 上高亮显示 MineColonies 的殖民地认领区块，支持颜色、名称提示和多维度。

**English：**

> Highlight MineColonies claimed chunks on Xaero's World Map with colony colors, borders, tooltips and multi-dimension support. Full server sync or client-only fallback.

## 中文详细描述

~~~markdown
# Xaero Claims

**在 Xaero's World Map 上直接查看 MineColonies 的殖民地认领范围。**

Xaero Claims 是一个适用于 Minecraft 1.20.1 / Forge 的地图辅助模组。它为 MineColonies 与 Xaero's World Map 提供联动：把殖民地已认领的区块高亮显示在 Xaero 全屏世界地图上，让你不必飞到领地现场也能确认边界、规划扩张或寻找合适的建筑位置。

本模组是通用模组，不绑定任何整合包、特定存档或预置数据。只要整合包或服务器使用 MineColonies 与 Xaero's World Map，就可以安装使用。

## 主要功能

- **认领区块高亮**：使用半透明填充与较亮的边框标记认领区块；同一殖民地的相邻区块共享边框，领地轮廓更清晰。
- **殖民地颜色与名称提示**：优先使用殖民地自身颜色；鼠标悬停在认领区块上会显示殖民地名称，多个殖民地共同认领同一区块时依次列出。
- **多维度支持**：主世界与模组的其他维度分别记录、分别显示，不会串维度。
- **服务端完整同步**：服务端安装本模组后，会读取存档中的认领记录（包括尚未加载区域的认领与延迟加载的认领）并同步完整快照。即使是从未到访过的区域，也能在地图上看到领地边界。
- **客户端兜底模式**：远程服务器未安装本模组时，客户端会根据 MineColonies 已同步到本地的认领数据绘制局部范围，无需服务器改动。
- **只读展示**：只在地图上叠加高亮与名称提示，不修改世界、区块、存档或殖民地数据。

## 两种使用方式

| 场景 | 客户端 | 服务端 | 显示效果 |
| --- | --- | --- | --- |
| 单人游戏 | 安装本模组 | 内置服务端自动加载 | 扫描存档并显示完整认领范围 |
| 自建 / 多人服务器 | 安装本模组 | 安装同一个 JAR | 完整快照同步，可显示全图领地 |
| 未安装本模组的远程服务器 | 安装本模组 | 无需改动 | 仅显示已同步到本地或本次会话加载过的认领 |

## 安装方法

1. 准备 Minecraft 1.20.1 与 Forge 47.x，使用 Java 17。
2. 在客户端安装 MineColonies、Xaero's World Map 及其所需的 XaeroLib。
3. 将 `xaeroclaims-1.0.2.jar` 放入客户端的 `mods/` 目录。
4. 如果想查看全图所有殖民地，请把同一个 JAR 也放入服务端的 `mods/` 目录。
5. 启动游戏，在殖民地附近等待数秒让数据同步，然后按 `M` 打开 Xaero 世界地图。

如果曾安装旧版本，请先删除旧 JAR 再放入新版本，避免重复加载。

## 环境要求

- Minecraft 1.20.1
- Forge 47.x
- Java 17
- MineColonies 1.20.1-1.1.1197 或更新版本
- Xaero's World Map 1.42.0 或更新版本
- XaeroLib 1.5.0（按 Xaero's World Map 的安装要求一并安装）

## 兼容性与注意事项

- 本模组针对 Xaero's World Map 1.42.0 的内部接口开发，Xaero 后续大版本更新后可能需要适配。
- 仅支持 Xaero 全屏世界地图，不支持 Xaero 小地图色块。
- 客户端兜底模式只能显示 MineColonies 已同步到客户端或本次会话中加载过的认领，客户端从未收到过的远方领地不会凭空出现。
- 本模组是通用模组，不依赖任何特定整合包；服主或整合包作者可以直接将其加入自己的模组列表。
- 本模组与 MineColonies、Xaero's World Map、XaeroLib 的作者无隶属或背书关系。

## 链接

- GitHub：<https://github.com/DiorHoly/xaeroclaims>
- 问题反馈：<https://github.com/DiorHoly/xaeroclaims/issues>
~~~

## English Description

~~~markdown
# Xaero Claims

**See MineColonies claims directly on Xaero's World Map.**

Xaero Claims is a lightweight map companion mod for Minecraft 1.20.1 on Forge. It connects MineColonies and Xaero's World Map by highlighting claimed chunks on the fullscreen world map, so you can check colony borders, plan expansion, and find space for new buildings without traveling to the site.

It is a general-purpose mod with no dependency on a specific modpack, save, or pre-generated data. Install it in any Forge 1.20.1 modpack or server that uses MineColonies and Xaero's World Map.

## Features

- **Claimed chunk highlighting** — semi-transparent colored fills with brighter borders. Adjacent chunks belonging to the same colony share borders for a cleaner territory outline.
- **Colony colors and tooltips** — uses each colony's own color when available. Hover over a claimed chunk to see the colony name; if several colonies claim the same chunk, all names are listed.
- **Multi-dimension support** — claims are stored and rendered separately for the Overworld and modded dimensions.
- **Full server sync** — when installed on the server, the mod reads claim data from the save (including unloaded areas and pending chunk-load claims) and syncs a complete snapshot, allowing claims to appear even in areas the player has never visited.
- **Client-only fallback** — when playing on a server without this mod, the client highlights claims that MineColonies has already synced locally. No server-side changes are required.
- **Read-only overlay** — only draws highlights and tooltips on the map. It does not edit the world, chunks, saves, or colony data.

## Installation

1. Use Minecraft 1.20.1 with Forge 47.x and Java 17.
2. Install MineColonies, Xaero's World Map, and the required XaeroLib on the client.
3. Put `xaeroclaims-1.0.2.jar` into the client's `mods/` folder.
4. For full map coverage, put the same JAR into the server's `mods/` folder as well. In singleplayer, the integrated server handles this automatically.
5. Launch the game, wait a few seconds near a colony for data to sync, then press `M` to open the Xaero world map.

Remove any older version of the mod before installing a new JAR.

## Requirements

- Minecraft 1.20.1
- Forge 47.x
- Java 17
- MineColonies 1.20.1-1.1.1197 or newer
- Xaero's World Map 1.42.0 or newer
- XaeroLib 1.5.0 (install it alongside Xaero's World Map as required by Xaero's World Map)

## Notes and Limitations

- Built against Xaero's World Map 1.42.0 internals; future major Xaero updates may require an update to this mod.
- Supports the fullscreen Xaero world map only. Xaero's minimap block highlights are not included.
- In client-only fallback mode, only claims that MineColonies has synced to the client or that were loaded during the current session can be shown. Distant claims the client has never received cannot be displayed.
- This is a standalone mod. Modpack and server owners are free to include it alongside MineColonies and Xaero's World Map.
- Not affiliated with or endorsed by the authors of MineColonies, Xaero's World Map, or XaeroLib.

## Links

- GitHub: <https://github.com/DiorHoly/xaeroclaims>
- Issues: <https://github.com/DiorHoly/xaeroclaims/issues>
~~~

## 平台标签与分类建议

- **类别**：实用工具（Utility）、地图（Map）、服务器（Server）
- **支持的加载器**：Forge
- **支持的游戏版本**：1.20.1
- **环境设置**：客户端必需；服务端可选
- **标签 / Keywords**：`minecraft`, `forge`, `minecolonies`, `xaero`, `xaeros-world-map`, `claims`, `claimed-chunks`, `territory`, `colony`, `map-overlay`, `utility`, `1.20.1`
- **中文关键词**：`我的世界`, `MineColonies`, `殖民地`, `认领区块`, `Xaero世界地图`, `领地高亮`, `Forge`

## 发布前检查清单

- [x] 仓库已去除旧品牌前缀，统一使用 `Xaero Claims` / `xaeroclaims`
- [x] 源码已通过 Gradle 构建，模组元数据、Mixin 配置与语言文件命名一致
- [x] GitHub 仓库已公开，可直接作为源码与问题反馈链接
- [x] 已设计并导出原创图标（512px 平台版、1024px 母版及 256/128/64px 派生尺寸），并接入模组列表
- [ ] 发布前进行一次游戏内实机确认：地图高亮可见、颜色正常、悬停提示显示殖民地名称
- [ ] 决定并添加开源许可证（当前为 `All Rights Reserved`，如不计划开源可保持现状）
- [ ] 将构建好的 `xaeroclaims-1.0.2.jar` 上传到发布平台或创建 GitHub Release
