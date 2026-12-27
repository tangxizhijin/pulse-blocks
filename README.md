# Pulse Blocks

**[下载最新版本](https://github.com/tangxizhijin/pulse-blocks/releases/latest)** · Minecraft Java 26.3 · Fabric · Java 25

Pulse Blocks 把愚人节快照 `23w13a_or_b` 的镐方块和放置方块带到生存模式。无需投票，合成后接上红石即可使用。

![左侧为镐方块，中间为放置方块，右侧为黄铜机械手正面贴图](docs/preview.png)

> **注意**　镐方块能破坏基岩、屏障和传送门。接通电源前，请先检查工作面的朝向。在多人服务器上，建议先确认这项能力符合服务器规则。

## 安装

1. 准备 Minecraft Java 26.3、Java 25、[Fabric Loader](https://fabricmc.net/use/installer/) 0.20.1 或更高版本，以及对应 26.3 的 [Fabric API](https://modrinth.com/mod/fabric-api)。测试使用 Fabric API 0.169.0+26.3。
2. 从 [Releases](https://github.com/tangxizhijin/pulse-blocks/releases) 下载以 `.jar` 结尾的模组文件。退出游戏，移走旧版 Pulse Blocks，再将新 JAR 放入实例的 `mods` 目录。
3. 启动游戏。多人游戏需要在服务端和所有客户端安装相同版本。

## 工作台配方

两个配方的左、右两列均放满圆石，每次产出一个方块。

| 方块 | 中列上格 | 中列中格 | 中列下格 |
| --- | --- | --- | --- |
| 镐方块 | 钻石镐 | 留空 | 红石粉 |
| 放置方块 | 漏斗 | 红石粉 | 弓 |

获得钻石镐或漏斗时解锁对应配方。也可以在创造模式的红石物品栏中找到两个方块。

```mcfunction
/give @s pulseblocks:pickaxe_block
/give @s pulseblocks:place_block
```

## 使用

正面的钻石镐或黄铜机械手图案朝向工作位置。放置方块使用独立绘制的 32×32 正面贴图，无需安装机械动力。支持上下和四个水平方向。每次从无信号变为有信号后等待 1 游戏刻执行一次，断电后可以重新触发。短脉冲有效。同时对准同一格并触发时，镐方块先执行。

- 镐方块直接调用世界的破坏逻辑，跳过硬度检查。钻石镐仅为合成材料。掉落由游戏战利品表决定，基岩等不会因此变成可获得物品。含水方块破坏后保留对应流体。
- 放置方块沿用快照的取料顺序，优先选择背面容器或容器实体的第一个非空可见槽位，再考虑地面掉落物。只有放置成功才消耗一件。前方受阻、不满足放置条件或选中非方块物品时，本次操作结束，物品留在原处，不投出，也不跳到下一个槽位。解除阻挡后需再次给出红石脉冲。背面红灯代表受电，方块自身没有储物界面。
- 紫水晶农场中，镐方块每次打碎成熟紫水晶簇会掉落 2 个紫水晶碎片。未成熟的紫晶芽不会掉落碎片。

## 特殊方块测试

26.3 Fabric GameTest 已验证镐方块能用一次红石脉冲移除黑曜石、伸出的活塞头、基岩、下界传送门、末地传送门、末地折跃门、已装末影之眼的末地传送门框架和屏障。测试使用完整下界传送门、两座独立的末地传送门和带基岩外壳的折跃门。原版邻接更新仍然生效，破坏下界传送门的一格可能导致整片门面消失。详见[测试代码](tests/PulseTest.java)和 [1.1.0 测试记录](tests/results.txt)。

## 本地构建和验证

Windows PowerShell 脚本使用 PATH 中的 JDK 25 和本地已安装的游戏依赖。仓库不包含 Minecraft 本体、Fabric API 或启动器文件。脚本适用于版本目录内有同名 JAR、JSON 和独立 `mods` 文件夹的启动器，依赖库位于游戏根目录的 `libraries` 中。

默认查找 `%APPDATA%\.minecraft` 或 `C:\.minecraft` 下的 `26.3-Fabric`。如果目录不同，请在同一 PowerShell 窗口设置以下变量，替换为自己的路径和版本文件夹名。

```powershell
$env:MINECRAFT_HOME = 'D:\Games\.minecraft'
$env:MINECRAFT_PROFILE = '26.3-Fabric'
```

在仓库根目录执行下列命令。编译结果位于 `project/build/`。

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File project/build.ps1
powershell.exe -NoProfile -ExecutionPolicy Bypass -File test.ps1
powershell.exe -NoProfile -ExecutionPolicy Bypass -File client.ps1
```

`test.ps1` 在仓库的 `run/` 下运行独立 Fabric GameTest，每次重新生成测试世界。`client.ps1` 使用 26.3 客户端解析器检查模型、方块状态和贴图引用，无需打开游戏窗口。

在 `project/` 下执行 `java Artwork.java` 可重新生成自制像素贴图。侧面及镐方块背面由游戏提供侦测器材质。

Pulse Blocks is an unofficial Minecraft mod. It is not affiliated with or endorsed by Mojang or Microsoft.
