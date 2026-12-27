# 第 45 批 · 静态交接

> 本页统计保留第 45 批快照。第 46 批资源账尚未重新核销。交接表的 storage 行已按[第 47 批兼容性报告](COMPATIBILITY_REPORT.md)更新。

**本轮停在 45/45，仍有阻塞，不能据此发布。** 工作区 mcdia1/Summoner1.21.1 的 main 从 b50a92c 接续，目标 Minecraft 1.21.1、NeoForge 21.1.x、Java 21，保留 ageofminecraft。01–38 的源码沿用已有提交，原有 11 项本地文档修改保留。39–45 未构建、编译、测试、打包或启动游戏，未提交或推送。

- [基线](BASELINE.md)固定为 [The-Engender-Mod 5972042](https://github.com/Mrbt0907/The-Engender-Mod/tree/5972042a900176ce118993269e047df818faf03a)。上游 425 个 Java 文件含 528 条声明，有效注册看 EEntity、EItem 和 EBlock。
- [逐项交接表](audit/handoff.tsv)按 category 和 legacy 定位，共 1,844 条。IMPLEMENTED 表示找到该栏主要实现路径，PARTIAL 包括回退或行为差异，BLOCKED 缺输入或可靠映射，EXCLUDED 有未注册或未挂接等依据。绑定、原版外观和旧档兼容分别核对。
- [本轮文件清单](audit/changes_39_45.tsv)区分新增、修改和在既有工作上接续编辑的文档。[批次报告](MIGRATION_REPORT.md)保留历史记录，本页采用第 45 批口径。

## 清点结果

| 类别 | 总数 | 已实现 | 部分 | 阻塞 | 排除 | 差额与入口 |
|---|---:|---:|---:|---:|---:|---|
| 实体 | 69 | 24 | 45 | 0 | 0 | [实体表](audit/entity_coverage.tsv)中 55 主体、3 风暴部件、11 投射物和辅助实体均 BOUND。差异含替代外观、技能、护盾与旧状态 |
| 刷怪蛋 | 55 | 55 | 0 | 0 | 0 | [颜色及追踪距离](audit/entity_batches.tsv)对照 FriendlySpawnEgg |
| AI | 17 | 11 | 4 | 0 | 2 | [进退条件](AI_MIGRATION.md)中跟随、避让、交易和破门有差异。旧上肩与目标盒无构造点 |
| EItem 物品 | 198 | 186 | 12 | 0 | 0 | [分配表](audit/item_batches.tsv)含 119 基础、71 召唤及控制、8 特殊。容器、五把刀、载具、查看器、龙角和指挥杖仍有差异 |
| 方块 | 2 | 1 | 1 | 0 | 0 | 守卫方块和融合机。后者的旧库存格式待核。beacon_spc 注册被注释，SSensor 未登记 |
| 方块物品 | 2 | 2 | 0 | 0 | 0 | EngenderBlocks 另行注册。连同 EItem 和蛋共 255 个物品 ID，均有模型 |
| 模型目录 | 51 | 12 | 36 | 0 | 3 | [来源](audit/model_sources.tsv)含 1 个接口。多处复用原版骨架，排除未用的 GiantMagmaGolem、PrisonSpider 和 Sans 模型 |
| 渲染目录 | 99 | 27 | 68 | 0 | 4 | [62 个入口和 37 个层](audit/render_coverage.tsv)。CreeperGlow、GhastEyes 旧绘制为空，风暴 Eyes、TDOverlay 旧入口未挂接 |
| 资源 | 850 | 154 | 218 | 468 | 10 | [逐文件表](audit/resource_status.tsv)中四列分别为迁移、替代、等待、排除。原文件与 resources.tsv 的 850 个 SHA-256 均相符 |
| 旧档和同步操作 | 501 | 320 | 140 | 17 | 24 | [按文件、行、操作和键定位](audit/storage_status.tsv)。排除未注册的 Sans 与 BeaconSPC |

501 条包含 399 次 NBT 操作和 102 次同步键定义。按类和键合并为 264 项，同键有部分差异时按部分计，得 169 已实现、70 部分、10 阻塞、15 排除。仅看 NBT，163 个类内键中 115 已实现、32 部分、7 阻塞、9 排除。同名键仍须验证编码。Anti、SitResting、MorphTime、PolymorpherData、关联 id、药云 DurationOnUse 和 ReapplicationDelay 缺可靠恢复路径。

## 各批继续位置

| 范围 | 主要入口 | 待处理 |
|---|---|---|
| 01–07 | [依赖](DEPENDENCY_REPORT.md)、OwnerData、Nexudium、FriendlyProgress、FriendlyDamage、鸡和目标选择器 | 公共类无 Baubles 或 Curios 硬引用。确认可选饰品 API、Evoker 护盾提供方及旧状态样本 |
| 08–17 | FriendlyEntities、FriendlySpecies 及各 tier | 核对村民 Offers 和 Inventory、末影人 carried 数字及元数据、特殊骑士与职业 |
| 18–25 | EngenderItems、[60 组融合](audit/fusion_recipes.tsv)、FusionBlockEntity、EngenderProjectiles | 60 组输入、产物、双费用和耗时与表相符。补旧栈、等级、特殊斩首与药云 |
| 26–35 | FlyingBoss、MultipartBoss、StormConversions、StormParts、EntityDarkness | 死亡幂等、转换收据、断核、储备生命和多部件伤害。缺反作弊与 hardmode 台词 |
| 36–40 | [模型绑定](audit/model_bindings.tsv)、[层序](audit/render_layers.tsv)、StormMeshes、StormRenderer、FriendlyDragonRenderer | 5 组风暴网格共 120 个方盒。检查切阶段、幻象与远裁。五个空入口限云、闪电、解离、霜冻和不可见尖牙 |
| 41–42 | [资源账](RESOURCE_MANIFEST.md)、[声音表](audit/sound_status.tsv)、BossMusic、DialogueQueue | 等待 192 张图、141 段 OGG、1 份可用声音定义、41 个配方和 93 张战利品表。78 个声音注册中 68 个匹配旧定义、10 个无定义。battleStart 和 sansTalk 无注册，三处 chaosguardiantheme 引用缺音频 |
| 43 | WeaponEnchantments、EngenderEffects、enchantment、biome_modifier、monster_room_mobs | 7 附魔、2 效果、3 药水、3 酿造、2 水中放置、4 群系生成、14 地牢权重。核对触发、死亡经验与数据包合并 |
| 44 | FriendlyTrigger、StatusMenu、FusionMenu、TeamCommand、EngenderConfig、WorldEvents、MobTickets | 菜单权限、事件时序和 5×5 票据。旧宝箱 main 池权重注入待迁移。debugMode、loreFriendlyMode、grief、regeneration、hunger 等缺可靠消费点 |
| 45 | 本表及 CHECKPOINT | 暂停。优先解除旧档和素材阻塞，再按下表取得运行证据 |

## 旧队伍与备份

固定上游 NexudiumServer.loadData / saveData 把世界下的 engender 和 nexudium 传给 [MAC 2.5 FileUtil 第 45–96 行](https://github.com/Mrbt0907/Minecraft-Adventures-Core/blob/cc6e470bac91a76fd1677b10a67526db1dc1cad4/src/main/java/net/endermanofdoom/mac/util/FileUtil.java#L45-L96)。MAC 写压缩 .dat，主文件读取成功后复制 .bak，异常时尝试备份。备份可能早于最近一次保存。

1. 所有维度通过主世界 SavedData 读取 `data/ageofminecraft_nexudium.dat`。已存在却无法解码时，LegacyTeams 拒绝覆盖。
2. 仅当现代文件不存在，先读 `engender/nexudium.dat`，失败再读 `engender/nexudium.dat.bak`，两份都不存在才建空目录。两份都坏时保留两次异常并停止导入。旧文件只读，单次解码上限 64 MiB。
3. 根键为队伍 UUID，EngenderTeam 兼容 leader UUID 和 leaderMost/leaderLeast，保留 hasHealthBoostI。导入成功标脏，写入现代路径。实体 OwnerUUID 优先于 Owner，保留未解析值，首次追踪通过同步字段下发。离线或跨维只影响同世界引用和行动，无需清除主人。
4. 旧物品、方块数字 ID、嵌套交易、药水和变形需要副本样本。完整旧世界升级、跨版本区块回写和旧客户端互通均未验证。

## 实施选择

- 旧 destroyteam 全部权限为 0。现 only 清理本人单位，wild、not、all 要求权限等级 2，限当前维度已加载实体。命令直接移除实体，未执行。
- 自然替换默认关闭，仅在自然生成首 tick 检查，跳过命名和骑乘对象。复杀龙蛋按物品追加，保留首杀历史，与旧私有字段写入有差异。Darkness 击败标记限当前世界会话。
- 缺图时采用原版模型或精灵。未导入或补作音频。39 个等级条件配方及 seed、foodMeat 各 1 个待核。133 个转换配方中的部分矿辞采用原版材料，跨模组接受范围可能缩小。14 个进度中 make_command_staff 父引用指向实际文件 make_chaos_staff。
- 分发前核对衍生源码、美术、音频及第三方许可。未引入旧 MAC 或 Forge 库。

## 后续验证，按风险排序

以下项目均未执行。仅在获准运行后使用临时目录和存档副本，保留可恢复的原始备份。

| 风险 | 环境 | 场景与通过条件 |
|---|---|---|
| P0 | 工程与数据加载 | Java 21 编译两侧，冷启动和重载。检查注册、资源、标签、进度、配方、附魔与生成数据。无必需 ID 缺失、重复注册、解码失败或服务端误载客户端类 |
| P0 | 单元与存档副本 | 主文件正常、仅备份、主坏备好、双坏、现代文件损坏、空目录、重复队长、离线主人、旧栈和等级边界。旧文件哈希不变，坏档拒绝覆盖，两轮读写不丢归属和计数 |
| P0 | 专服双客户端 | 追踪、跨维、断线、换主、撤销交易、伪造菜单交互、并发取出、重复召唤与死亡。无越权、复制或重复奖励。关服及重启后无孤票，负坐标和重叠票据分别释放 |
| P1 | 单人 | 各阶召唤、英雄、训练、60 融合、三药水、七附魔、进度和生成权重。核对龙首杀与复杀、风暴 12500 / 50000 / 250000 / 300000 前后及断核、Darkness 结晶、音轨竞争、强制对白、暂停和缺资源回退 |
| P1 | 性能 | 固定种子与视距对比空场、百单位、多个首领和满部件风暴。记录 tick 分位数、堆分配、GC、帧时、强载数和网络量。确认同中心不重建票据、无持续增长、无逐帧重烘焙 |
| P2 | 原版、Sodium、Iris 光影 | 同机位昼夜、边缘裁剪、半透明遮挡、近远切换和资源重载。检查发光眼、光束、溶解、披风装备、阴影及后续实体着色状态，按版本留图 |
