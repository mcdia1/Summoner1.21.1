# 成年利维坦联动

适用 Minecraft 1.21.1、NeoForge 21.1.268 和灾变 3.33。联动按上游 [10e21131b8eb2ce92be416409f91925e8c5decf0](https://github.com/lender544/new1.20.1/tree/10e21131b8eb2ce92be416409f91925e8c5decf0) 与 [Modrinth PsPYpoCC](https://modrinth.com/mod/46KJle7n/version/PsPYpoCC) 核对。发布包 SHA-1 为 `f0310277167c82fd16a5c2bab220b5c5c262f133`。

客户端和服务端均须安装对应版本的灾变及其前置才能使用联动。没有灾变时召唤物品隐藏且无法使用。备份世界后再升级或移除依赖，原生利维坦的存档依赖灾变。

## 测试方法

1. 用 `/give @s ageofminecraft:the_leviathan` 获取召唤物品，在宽阔深水区对方块使用。物品沿用海洋之心图标，无合成配方。生成失败不消耗物品。
2. 在另一片水域用 `/summon cataclysm:the_leviathan` 创建野生对照。两者都使用灾变的模型、碰撞部件、Boss 血条和战斗逻辑。只有前者具有 `ageofminecraft:leviathan_bond` 附件。
3. 将主人、同队玩家、同主友军放在近处，远处放置僵尸。核对选敌、抓取释放、光束、冲锋、水雷及裂隙。测试途中换队、关闭 PvP、主人掉线、区块重载及服务端重启。
4. 玩家默认中立。只有与主人或利维坦发生战斗，且通过队伍及 PvP 检查时才可能成为目标。主人不在同一维度或施法者暂时无法解析时，暂停新的攻击并拦截未确认的效果。原生方块破坏仍生效。

## 离线验证

依赖已缓存后，设置环境变量 `CATACLYSM_JAR` 指向上述灾变发行包，运行 `bash gradlew --offline test jar`。字节码测试只读取 JAR，未设置变量时跳过。离线检查不覆盖游戏内 Mixin 应用、网络同步、动画及实际战斗表现。
