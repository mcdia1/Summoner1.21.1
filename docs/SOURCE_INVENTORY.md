# A0 · 源码清单

[基线](BASELINE.md)的 425 个 Java 文件全部通过 Tree-sitter 语法解析，共 **80,764 行**，包括空行、注释与无换行符的末行。用 wc -l 仅计换行符为 80,560。共有 528 个具名类型，其中 503 个类、17 个接口、8 个枚举。425 个顶层类型和 103 个嵌套类型分别跟踪，匿名类的引用归属外层。解析不涉及类型检查。

## 模块和注册

下表左栏路径相对于 `src/main/java/net/minecraft/AgeOfMinecraft/`。文件数、注册调用数与游戏内的实例数分别统计。

| 路径 | 文件 | 实际入口与核对范围 |
|---|---:|---|
| 根包 | 5 | EngenderMod，CommonProxy，ClientProxy，配置、兼容性检测 |
| entity | 143 | 22 个直属文件，17 个 AI，11 个 cameos，3 个 other，1 个 sources，Tier 1–6 各 9、8、10、17、21、7 个直属文件，另有 17 个 dragonphases 文件 |
| models / renders | 51 / 99 | 含 37 个以 Layer 开头的渲染文件。迁移时保留动画、幻象、姿态、部件、特效、层顺序 |
| items / blocks | 77 / 9 | EItem 注册 198 个不同 ID，EBlock 另注册 mob_spawner_spc、guard_block 两方块及两个方块物品。beacon_spc 注册在上游即已注释 |
| gui / network | 2 / 1 | 融合和状态界面，CommonProxy 服务端只为融合创建 ContainerMobSpawner。NetworkReciever 处理一个客户端命令，未见独立消息类 |
| registry / particles | 12 / 2 | 78 个声音注册，EParticle 在贴图拼接时加载 powerup_darkness。粒子类数量不能当作粒子类型注册数量 |
| enchantments / effects | 7 / 3 | EEnchant 注册 7 项，EEffect 注册 2 效果、3 药水类型及 3 条酿造关系 |
| events / triggers / commands | 2 / 2 / 1 | 区块强载、事件、两个进度触发器、一条服务端命令 |
| nexudium / api / util | 4 / 2 / 3 | 队伍、持久化、同步、接口、颜色、数学和注册工具 |

* [实体总表](audit/entities.tsv)按 EEntity 的行号关联 69 个独立注册、55 个刷怪蛋与 69 处 ClientProxy 绑定。跟踪距离为旧版方块单位，更新间隔 1，启用速度同步。不可直接把方块距离传给以区块为单位的新接口。另有 2 处水中放置和 4 处原版生物生成调整，ESpawner 还有 14 个地牢刷怪条目。
* 五处 RenderNullEntity 原始绑定分别是 EntityAreaEffectCloudOther、EntityPortalLightning、EntityDisintigrationRay、EntityInvisibleFangsProjectile、EntityFrostRay。检查各自特效来源，不扩展此处理到其他实体。表中模型和层只列渲染类直接构造的名字，继承、共享层与条件分支仍需逐项核对。
* [物品 ID](audit/items.tsv)从 EItem 的注册字段回溯固定构造参数或实现内 setRegistryName。MobSpawnerRecipes:24–83 有 60 个融合输入，独立于 174 份配方 JSON。CommonProxy:78 仅绑定一个方块实体。ELoot 含 92 处表注册。
* [事件](audit/events.tsv)记录 13 个 SubscribeEvent，其中 EngenderEventHandler 11 个，EParticle、EngenderMod 各 1 个。另有三个 Mod.EventHandler 和两处可选接口注解。核对生命周期还需看手工注册及普通回调，例如 CommonProxy 和服务器启动事件。

## 类型、耦合与两端隔离

[类型表](audit/classes.tsv)列出原类、声明起始行（含注解）、继承、接口、文件行数、客户端线索、反射位置、可能依赖数和循环组。[引用边](audit/references.tsv)逐文件对列出行号，[导入](audit/imports.tsv)和[外部符号](audit/external.tsv)供追踪第三方调用。外部符号按文件、行、类型、方法及符号聚合，同一行重复调用只列一次。详见[依赖报告](DEPENDENCY_REPORT.md)。

根据显式导入、同包、通配导入、限定名和语法树标识符构建 1,995 条候选引用边，Tarjan 算法检出 19 个多文件强连通分量。最大一组有 222 个文件，含共享父类、具体实体、注册和物品。只解析语法时无法消除同名类型、局部遮蔽或推断全部实例调用。结果用来选择一起迁移的模块，不能据此断定初始化顺序或运行时死循环。

159 个文件按包或职责归为客户端候选，连同直接客户端 API 和 SideOnly 线索共涉及 249 个文件。公共父类含仅客户端方法，CommonProxy 引用 GUI，EItem/EBlock 同时注册名称和渲染。目标版需把界面、音频播放、模型、渲染和客户端事件移至物理客户端入口。隔离时必须保留服务器逻辑。

main 未见 AT 文件、FMLAT 声明、ASM 转换器、Mixin 配置或 coremod 入口。5 个文件含反射调用，涉及 EntityFriendlyCreature、EntityDarkness、EntityDarkProjectile、EngenderEventHandler、EntityEvoker。其他分支的 AT 不能直接作为 main 的依据。

## 高风险实体与存档

| 源文件 | 行数 | 继承与迁移核对点 |
|---|---:|---|
| entity/EntityFriendlyCreature.java | 4,825 | EntityCreature，IEntityOwnable、ITeamedMobs。18 个同步键，7 个自定义属性。重点查 onUpdateServer、attackEntityFrom、attackEntityAsMob、inflictEngenderMobDamage、复活、队伍和导航 |
| entity/tier5/EntityEnderDragon.java | 1,952 | EntityFriendlyCreature，含 IEntityMultiPart。核对 getParts、attackEntityFromPart、PhaseManager、飞行及 DragonPhase、CarryingCrystal、ID 重载 |
| entity/tier6/EntityWitherStorm.java | 1,650 | EntityFriendlyCreature，含 IMusicInteractable。核对 Growth、NoCommandBlock、阶段、头部、两种触手、骷髅弹、移动控制和死亡清理 |

[存储表](audit/storage.tsv)覆盖 42 个文件中 102 个同步键创建点和全树 399 处按方法名匹配的 NBT 访问候选。动态键标为 dynamic。未把 getter 次数当作独立键数。另列[游戏规则](audit/rules.tsv)，以 1 起算的行号和字节列区分同一行多次调用，包括 friendlyFire、disableExpItemDrops、disableCorpses，旧版加入世界时按需创建。

父类读写见 347–478 行。OwnerUUID 为字符串并兼容 Owner，读取优先 Level 再回退 TotalEXP，写入 TotalEXP。保留 CurrentBook 列表、PolymorpherData、七个属性缩写、英雄与计时字段、GPX/GPY/GPZ 守卫坐标。Nexudium 以队伍 UUID 为动态根键，含 leader 与 hasHealthBoostI。跨维度及重载时同时核对 MobChunkLoader 的实体票据、强载列表和移除清理。未承诺旧档直接升级。

建议先用 EntityChicken 验证公共模块。核对 AI 优先级 0/1/5/7、跟随距离、骑乘、投蛋、EggLayTime、ModelChicken 与三个渲染层，再扩展至其他 Tier。当前实体状态均为 NOT_STARTED。

## 复现与限制

需要 Python 3.12 和 [固定的语法解析依赖](../tools/requirements.txt)。在工程根目录执行以下命令，最后一个参数为独立、干净的基线检出路径。工具仅重建 docs/audit 中的 TSV，拒绝其他提交。资源哈希直接取自原文件，检出时应关闭自动换行转换。

```sh
python -m pip install -r tools/requirements.txt
python tools/audit.py ../reference
git diff --exit-code -- docs/audit
```

清单是基线快照。目标类实际接入后在迁移报告维护进度，避免重扫覆盖人工结论。
