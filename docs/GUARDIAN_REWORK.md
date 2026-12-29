# 0.8.5-indev.9 友军混沌守卫与混沌水晶

[下载 JAR](../dist/Engender_Mod-0.8.5-indev.9.jar) · [SHA-256](../dist/Engender_Mod-0.8.5-indev.9.jar.sha256) · [合成和召唤方法](CHAOS_GUARDIAN_BUILD.md#获取与指挥混沌守卫)

适用于 Minecraft 1.21.1、NeoForge 21.1.268、Java 21。先备份世界，移走旧版召唤师 JAR，客户端和服务端一起更新。制作和召唤混沌守卫还需要 Draconic Evolution 3.1.4.633、Brandon's Core 3.2.1.309 和 CodeChickenLib 4.6.1.537。召唤师 JAR 不包含这三个模组。

**冲撞和激光可以破坏建筑。** 建议在独立世界试用。可以用 `/gamerule mobGriefing false` 关闭整个世界的生物破坏。基岩、末地传送门、负硬度方块和拒绝破坏的保护事件会阻断激光。

## 从截图追到渲染器

对照龙之进化 [1.21 分支快照 6251e32](https://github.com/Draconic-Inc/Draconic-Evolution/tree/6251e32bc93eb4bfcd910236ec1eaa6546516229) 和本地 3.1.4.633 依赖，红色外观与末影龙轮廓可以同时出现。以下链接固定到核查过的源码。

| 上游位置 | 核查结果 |
| --- | --- |
| [客户端注册](https://github.com/Draconic-Inc/Draconic-Evolution/blob/6251e32bc93eb4bfcd910236ec1eaa6546516229/src/main/java/com/brandon3055/draconicevolution/init/DEClient.java#L122) 和[模型构造](https://github.com/Draconic-Inc/Draconic-Evolution/blob/6251e32bc93eb4bfcd910236ec1eaa6546516229/src/main/java/com/brandon3055/draconicevolution/client/render/entity/DraconicGuardianRenderer.java#L65-L69) | 上游专用渲染器在构造时请求 `ModelLayers.ENDER_DRAGON`。上一版直接使用这条路径，因此保留了原版龙的长嘴、短角和翼形。 |
| [材质定义和绘制](https://github.com/Draconic-Inc/Draconic-Evolution/blob/6251e32bc93eb4bfcd910236ec1eaa6546516229/src/main/java/com/brandon3055/draconicevolution/client/render/entity/DraconicGuardianRenderer.java#L37-L113) 和[纹理查询](https://github.com/Draconic-Inc/Draconic-Evolution/blob/6251e32bc93eb4bfcd910236ec1eaa6546516229/src/main/java/com/brandon3055/draconicevolution/client/render/entity/DraconicGuardianRenderer.java#L326-L328) | 上游身体使用 `draconicevolution:textures/entity/chaos_guardian.png`，查询接口返回原版龙纹理，眼罩和死亡遮罩也取自原版。红色皮肤来自已安装的 DE。 |
| [守卫实体](https://github.com/Draconic-Inc/Draconic-Evolution/blob/6251e32bc93eb4bfcd910236ec1eaa6546516229/src/main/java/com/brandon3055/draconicevolution/entity/guardian/DraconicGuardianEntity.java) 和[阶段控制](https://github.com/Draconic-Inc/Draconic-Evolution/tree/6251e32bc93eb4bfcd910236ec1eaa6546516229/src/main/java/com/brandon3055/draconicevolution/entity/guardian/control) | DE 自己维护飞行、转向历史、八个部件和战斗阶段。上游也使用原版龙振翅和吼叫事件。友军以主人为中心，独立筛选敌人，不接管混沌岛战斗。 |

本版为友军单独注册 `ageofminecraft:chaos_guardian#main`。仅在创建该友军的 DE 渲染器时提供新模型。普通末影龙和岛上 Boss 的模型注册保持原样。

- [GuardianMesh](../src/main/java/io/github/mcdia1/engender/client/renderer/GuardianMesh.java) 定义分叉头冠、短吻、獠牙、胸甲晶核、颈尾背鳍、翼肘和翼刃。翼膜每片只提交一个双面可见的面，减少透明重叠。冲锋时折翼收冠，蓄力时展翼、抬冠并点亮胸口，喷射时张颌。脉冲和翼肘角度按每只守卫的当前阶段重新计算。
- [DraconicGuardianClient](../src/main/java/io/github/mcdia1/engender/compat/draconicevolution/DraconicGuardianClient.java) 继续使用 DE 的姿态、护盾和蓄力特效。身体、纹理查询、发光和死亡遮罩统一使用 DE 守卫皮肤。恢复光束改成细光柱，蓄力期间仅绘制蓄力束。截图中的红色条带是否完全消失，仍需用相同视角实测。
- [DraconicGuardianBody](../src/main/java/io/github/mcdia1/engender/compat/draconicevolution/DraconicGuardianBody.java) 继续运行 DE 的飞行更新、历史姿态和八部位判定。机动、滑翔和蓄力使用不同的振翅频率。守卫主题改为包内已有的 `chaosguardiantheme`。
- 卸载 DE 后，旧档守卫仍使用独立几何和本包水晶图上的红色及深色区域。缺少 DE 时没有原生护盾着色器、原生飞行和实体水晶，新制作与召唤入口继续关闭。卸载前备份存档并移走第三方装备。

## 混沌水晶与战斗

1. 主人在线、存活、同维度且未旁观时，头顶生成**混沌水晶**，无需手动放置。注册名保留 `ageofminecraft:guardian_shield_crystal`。普通伤害不能破晶，接受 DE 识别的混沌级玩家近战和混沌箭。
2. 破晶立即中断大招及蓄力保护，停止水晶回血和回盾，保留剩余护盾。普通冲锋、轰炸和掩护射击继续。经过 **1,200 游戏刻**自动重生并重新允许选取大招。正常刻速约 60 秒。召回只改变驻守和位置，不能跳过计时。
3. 水晶完整且主人到守卫的三维距离 **不超过 50 格** 时，生命和护盾各自按缺口逐步补满，需累计 **2,400 个有效连接刻**，正常刻速约 120 秒。离开范围暂停进度，回来继续。再次掉血或掉盾从当前值重新计时。空闲且未驻守的受损守卫会缩小盘旋范围。普通末影龙仍使用原有 20 格恢复规则。
4. 大招蓄力时保护主人与守卫，引力井只限制敌人。移除强化凋灵以及等待护卫被清除的阶段。多段轰炸直接从外圈开始，接着轰炸中心、围绕主人随机落弹，最后使用 DE 弹幕。激光与定点齐射继续保留。
5. 守卫存档版本升至 3，保存护盾、破碎状态、重生截止游戏刻和剩余恢复刻。旧档只有破碎标记时从首次加载开始计时。区块卸载期间世界时间继续推进，重新加载时按截止刻判断。主人离线或异维度不清除归属。旧版强化凋灵不会再生成。保留 `draconic.guardianShield` 容量配置，旧版延迟和充能时间参数不再生效。

## 校验与手测

本次使用 JDK 21 离线执行 `./gradlew --offline clean compileJava test jar` 和 `./gradlew --offline test -PwithDraconic=true`。两套环境各通过 55 项测试。另行检查可选依赖隔离、Mixin 转换、三个联动配方、注册映射、中英文键及占位符。

离线构造 DE 动画模型并检查自定义几何。默认皮肤下 396 个实体面取样区域均不透明，4 片翼膜保留透明区。四个方向的恢复束两端中心误差均小于 0.001 格。上传的水晶、火球 PNG 和动画配置逐字节保留，水晶使用上半张图，火球按原配置每刻一帧循环 8 帧。未启动游戏，以下项目还需要实机确认。

- 从主人头顶向上看，再从侧面观察冲锋、盘旋、蓄力和激光。检查头冠、翼膜、翼肘和光束，并比较 F3+B 碰撞位置。切换资源包或重载后复查。
- 两只守卫同时在场，分别处于冲锋和蓄力阶段，检查动作、血条和主人归属。普通末影龙与敌对守卫应维持各自外观。
- 破晶后在第 59 秒尝试召回，检查没有提前恢复。第 60 秒验证水晶重现与大招可用。无新伤害时在 50 格内观察两分钟，在 51 格外暂停后返回。重进世界及主人换维度后复查。
- 观察整套多段轰炸，确认没有强化凋灵。确认主人与友军免受己方弹幕和引力井影响，受保护方块能阻断激光。
