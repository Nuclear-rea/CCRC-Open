# CCRC Open · 0.2.178

**本仓库原创扩展仅限非商业使用** · [授权说明](#许可) · [致谢](CREDITS.md)

Minecraft Java 1.20.1 / Forge · 中文控制室模组扩展

本仓库公开从 CCRC 0.2.177 升级到 0.2.178 的功能源码和本地构建工具。构建需要自行提供有权使用的 0.2.177 基础包。仓库不包含基础包源码、整合包、游戏存档或音频文件。工业吊灯的模型和贴图随源码提供。

特别感谢 **Koyot Digital**、**Oakridge Nuclear Power Station**、[HaiOu-Redstone / CC_RC](https://github.com/HaiOu-Redstone/CC_RC) 及 CCNR 社区。详见[中英文致谢](CREDITS.md)。

## CCNR-RP 合并说明

感谢 [bananaxiao2333](https://github.com/bananaxiao2333) 和 CCNR 团队开发的 [CCNR-RP](https://github.com/bananaxiao2333/CCNR-RP)。该模组提供角色管理、阵营关系、职业装备和经验结算等角色扮演功能。

CCRC 0.2.177 基础包已将 **CCNR-RP 2.35.0**（`ccnr_rp`）合并到同一个 JAR 中，0.2.178 沿用此合并方式。使用合并包时，请勿再安装独立的 CCNR-RP，以免重复加载。需要查看或修改 RP 源码时，请访问上方原作者仓库。

CCNR-RP 保留其[原始 MIT 许可](https://github.com/bananaxiao2333/CCNR-RP/blob/main/LICENSE)和 `Copyright (c) 2026 CCNR` 声明。合并包内的 `META-INF/LICENSE-CCNR-RP.txt` 包含许可全文。本仓库的非商业限制不适用于 CCNR-RP 本身。

## 工业三管吊灯

`src/lamp` 为 CCRC 增加两格吊灯 `cc_rc:triple_lamp`。此功能使用 GFBS Main 2.0-alpbv.1052 的常规灯网，采用 Minecraft 方块光。光源最高 15 级，向下最多 24 格，并向四边和四角补光。遇到遮挡会重新计算。照明范围取决于吊装高度和周围建筑。

使用 JDK 17 和 Gradle 8.8，将 GFBS Main 放入 `libs/`，准备本地有权使用的 CCRC 0.2.233 包。以下命令仅编译灯具，并将它合入指定的 CCRC 包，保留其余功能和语言条目。

```sh
gradle -PlampOnly jar
python tools/assemble_lamp.py libs/CCRC-0.2.233-tcr-CCNR-RP-2.35.0.jar
```

用 `build/CCRC-0.2.233-tcr-CCNR-RP-2.35.0-lamp.jar` 替换测试实例中的原 CCRC。保留原依赖，勿同时加载两个 CCRC 包或独立灯具预览模组。中间文件 `build/libs/lamp.jar` 不可单独安装。原型物品 `tcrlamp:triple` 不会自动迁移。

- 用 `/give @s cc_rc:triple_lamp` 获取吊灯。沿梁的方向看，右击梁底，确保前后两格上方均有支撑。
- 用 `/GFBsMain lamp control on @s` 和 `/GFBsMain lamp control off @s` 开关玩家所在维度的常规灯网。指令会影响该维度的其他联网灯具。
- 验证时检查两个半块的亮灭状态，拆除任一端应同时移除另一端。共用的补光点在最后一盏关联灯关闭时回收。

## 本版内容

- TCR 汽轮机控制室采用独立的西 A、东 B 两柜，共用原有机组状态、控制接口与联锁。空主手右键操作，需要交互和建造权限。两机联络开关仍是公共状态。
- 值班经理室提供带盖复位键、主控灯组顺开与顺关、限时故障演练。演练使用提示和音效，不会向机组写入真实故障。
- 主控台按立体按键和保护盖判定模式选择，停堆锁定时向玩家提示原因。
- 控制室指示灯和表盘区分工作亮度、底光与环境光。天车在桥架、吊钩、驾驶室及载荷位置采样光照。

## 构建

本地验证使用 JDK 17、Gradle 8.8、Python 3.13、ForgeGradle 6、官方映射和 Forge 47.4.20 编译依赖。游戏副本使用 Forge 47.4.29。请使用 Gradle 8.8 与 Python 3.11 或更高版本。初次构建需要访问 Forge 和 Maven 仓库。

在仓库根目录建立 `libs/`，放入以下本地依赖。

| 依赖 | 验证版本 |
| --- | --- |
| `CCRC-0.2.177-CCNR-RP-2.35.0.jar` | SHA-256 `c7bf0f5a3f5d5cdfab9326a565f73bd8f25d93e38493efc155bffbd9045bd7a8` |
| CC: Tweaked | 1.122.0 Forge 1.20.1 |
| GFBS Main | 2.0-alpbv.1052 |
| GFBS Auralis | 2.3.2 |
| Emberbium | 0.3.32-beta.127 |

```sh
gradle --no-daemon clean jar lightingTool
python tools/assemble.py
```

输出位于 `build/CCRC-0.2.178-CCNR-RP-2.35.0.jar`。中间产物 `panel.jar` 不能单独安装。工具校验基础包摘要、增量文件列表和归档完整性，遇到编译内容差异时会列出文件名。参考构建的 5,962 个归档条目解压后与本地 0.2.178 逐项一致，ZIP 时间戳和压缩方式可能影响整体 SHA-256。

## 场景与验证

工程依赖 Panel134B 场景。对空白地图安装不会生成电站。主控总线位于 `(-70,216,-450)`。TCR 两柜朝北，西 A 的 X 范围为 `-84…-77`，东 B 为 `-73…-66`，中间留三格。两柜的斜台位于 `Y=225, Z=-408`，背柜位于 `Y=225…227, Z=-407`。经理室使用原有 L 形台面。请在独立游戏副本中验证，勿用测试存档覆盖玩家进度。

本地单人副本检查覆盖 TCR 60 个控件命中、4 次分机隔离操作、18 条模式选择射线、三档联锁及经理室灯序。多人同步和其他地图未验证。本项目仅用于游戏。

## 许可

本仓库原创代码采用 [PolyForm Noncommercial 1.0.0](LICENSE)。允许非商业使用、复制、修改、二次开发和再分发，无需公开修改后的源码。商业使用须另行取得授权。具体许可范围以协议原文为准。

分发原版或修改版时，请附带许可全文或[协议链接](https://polyformproject.org/licenses/noncommercial/1.0.0)，并保留下列声明。

Required Notice: Copyright (c) 2026 Nuclear-rea

[首次提交 ed2391e](https://github.com/Nuclear-rea/CCRC-Open/tree/ed2391e7ea1ec940421f31f91b17c6a6921f7ead) 已按 MIT 发布，该版本的原有授权继续有效。

上游 CC_RC 的项目元数据标为 `All Rights Reserved`。基础包、合并模块和外部素材各自的授权不因本仓库而改变。发布本地构建出的合并包前，请单独确认相应分发权。
