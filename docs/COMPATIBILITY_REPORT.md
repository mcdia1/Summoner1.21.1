# 第 47 批 · 旧档与同步兼容性

本批在 main `b50a92c` 的已有工作区上接续。目标为 Minecraft 1.21.1、NeoForge 21.1.x、Java 21，沿用 `ageofminecraft`。对照[固定基线](BASELINE.md)和 [5972042 源码](https://github.com/Mrbt0907/The-Engender-Mod/tree/5972042a900176ce118993269e047df818faf03a/src/main/java/net/minecraft/AgeOfMinecraft)。只追踪能进入当前模组加载器、实体和物品读写方法的记录。未改写任何世界文件，未做整世界 DataFixer 转换，也未验证 1.12 世界能直接打开。

## 逐项结果

[旧操作表](audit/storage_status.tsv)以源文件、行号、操作和键定位，保留原 501 个定位。[交接表](audit/handoff.tsv)仅更新 storage 行。[现代同步字段表](audit/sync_fields.tsv)按声明类与字段列出 53 个槽位、序列化器、构造默认值和重载来源。旧字段有合并、改用装备同步和原版状态的情况，两个表的行数不能直接比较。

| 范围 | 总数 | IMPLEMENTED | PARTIAL | BLOCKED | EXCLUDED |
| --- | ---: | ---: | ---: | ---: | ---: |
| 旧 createKey | 102 | 84 | 12 | 0 | 6 |
| 旧 NBT 操作 | 399 | 301 | 71 | 8 | 19 |
| 合计 | 501 | 385 | 83 | 8 | 25 |

IMPLEMENTED 表示有可追踪的主要代码路径。PARTIAL 包括只覆盖已知数据格式、保留原值及行为差异。BLOCKED 需要额外证据。EXCLUDED 有未注册或未接入等依据。以上均为静态判断。

原 17 条 BLOCKED 中，16 条有对应实现。另一条为旧 `EntityFriendlyCreature:1469` 写入肩膀实体的 `id`，调用它的 `EntityAILandOnOwnerPlayersShoulder` 在固定快照未实例化，归入 EXCLUDED。重新追踪投射物的世界加载入口后，将下列 8 条原 PARTIAL 改列为 BLOCKED。

| 旧类与行号 | 数据 | 现代路径 | 未决证据与影响 |
| --- | --- | --- | --- |
| EntityLlamaSpitOther 97、99、113、114 | Owner 内的 OwnerUUIDMost / Least | 新生成时使用 LlamaSpit | 旧读法只取出 Owner 复合标签。没有可据以恢复旧实体及发射者的注册映射 |
| EntityEvokerFangOther 76、77、85、89 | Warmup、OwnerUUIDMost / Least | 新生成时使用 EvokerFangs | 无法可靠恢复已保存尖牙的预热时间与施法者 |

旧 `EEntity` 未找到这两个类的独立注册。需提供带顶层 `id`、版本和上述键的真实区块实体记录或对应注册代码，才能判断是否有可识别的保存形式。未将所有同种原版投射物拦截转换。

## 持久化与恢复

- **归属与队伍**　`OwnerData` 优先读取 OwnerUUID，缺键才回退 Owner。旧显式空字符串仍代表野生。共用 `LegacyUuid` 读取 UUID 数组、标准字符串或成对 long，成功后写 UUID 数组。旧玩家名通过服务端转换器和后续在线匹配解析。失败时原键保留，OWNER_UNRESOLVED 防止被当作野生。离线或异维度只会使本地 `getOwner()` 查不到玩家，不清除已保存 UUID。Nexudium 的 leader 采用同一 UUID 规则。现代 `data/ageofminecraft_nexudium.dat` 优先，缺失时才读取旧 `engender/nexudium.dat` 或备份，旧文件只读。
- **友军基类**　LastChance、Anti、SitResting、MorphTime 由存档和同步字段共用。受击或接令可解除休息，Anti 参与僵尸和骷髅日晒判断。Age 保留服务端数值，旧 IsBaby 可回退。跟随目标按本维度查找，守卫坐标有维度时只在对应维度恢复。旧尸体不重放死亡掉落。
- **变形**　对照旧 EntityEvoker 1701–1777，铁傀儡、巨人、凋灵和末影龙共用 PolymorpherData。只同步倒计时，实体元数据不下发整份施法者快照。还原在副本上校验旧 id、UUID、嵌套数据和装备，在所有已加载维度检查重复 UUID。加入原施法者成功后才移除活形态。存活时还原失败延后重试，死亡路径失败仍按普通死亡处理。未加载区块中的重复 UUID 无法据此排除。
- **书与物品栈**　按旧 EItem 的 58 项学习书构造顺序读取 BookID、CurrentBook 和 BookDurability。索引 0 且无实物不生成书。只移入空主手，冲突时原键和 EngenderUnresolvedBook 一同保存，避免下次重载重复生成。LegacyStacks 分流 Count、Damage、tag 和现代 count、components，处理已知模组物品、等级、余额及部分原版装备和农作物。未知 ForgeCaps 等拒绝转换。覆盖范围限于调用该读取器的位置，未接管玩家背包或其他模组容器。
- **村民**　Inventory 和 Offers 各按整组导入。旧 Recipes 先识别 Count，兼容固定商品、第二输入、uses、maxUses 及 30 个已知原版单附魔书编号。解码失败时保留对应原始数据，阻止用新交易覆盖。未知头颅 SkullOwner、其他附魔或扩展标签仍需样本。
- **融合方块**　完整核对 Items 的槽位和物品栈。无法完整读取时保留原列表，暂停菜单、放入及加工。此时拆除方块仍有丢失未解析内容的风险。旧自定义名称按纯文本处理。旧 TileEntityMonsterSpawnerSPC 132、143 只保留 Mana 低 16 位，按无符号下界读取，已丢失的高位无法推断。现代保存 int，菜单拆分传输。
- **承载器**　读取 captured 或旧 CUSTOM_DATA 中的 Entity，混合快照拒绝释放。手动释放校验主人、空间和已加载维度内的 UUID，成功入世才清对应键。对照旧 ItemCarrier 89–105 和 EntityItemCarrier，使用 ItemEntity 的更新与致命损坏回调，落地后不自然消失，初次添加拾取延迟。拾取和卸载不触发释放。致命损坏时尝试释放，失败则尝试生成保留快照的无敌掉落物，生成被拒会记录警告，仍有丢失风险。
- **末影人和药水云**　按旧可搬方块表转换 47 个原版编号及已知元数据，写 CarriedState，未知组合保留旧键。云读取施法者 UUID、Color、粒子名、ReapplicationDelay 和 DurationOnUse。覆盖 mobSpell、smoke、slime、dragonbreath，保留旧参数。基础药水时长按旧实现取四分之一，自定义效果按完整时长处理。LegacyEffects 覆盖编号 1–27，未知效果条目保留。旧 EntityPotionOther 的 CustomPotionColor 来自物品栈，优先读 POTION_CONTENTS，再回退 CUSTOM_DATA。
- **云的行为差异**　旧 370 行固定写入 5 tick 冷却。保留默认值与 20 tick 扫描间隔，非默认延迟超过扫描间隔时按目标 UUID 和云龄记录到期时间，写入 EngenderCooldowns。每个有效目标结算后应用 DurationOnUse。

## 客户端和服务端

1. 49 个直接声明的同步字段及传送门的 4 个目标槽由对应类初始化。构造默认值两端一致，服务端从 NBT 恢复，首次追踪依赖原版非默认值配对，后续走 SynchedEntityData 脏字段。新增槽位要求两端使用相同版本。实体首次追踪不依赖玩家重新登录。
2. 村民 CAREER、僵尸 CONVERTING、两类爬行生物各自的 IGNITED、蜘蛛 CLIMBING、旧猪人 OLD_SKIN、潜影贝 ANCHOR、龙的 CRYSTAL 与 DRAGON_ID、幻术师 DISGUISE_TIME、凋灵 HOVER 和 SPAWNED_SKELETONS 均见字段表。保留旧拼写 DiguiseTime。潜影贝坐标须三项齐全。凋灵缺悬停坐标时取当前位置。
3. 服务端保存转换时间和年龄，客户端接收转换标志和幼年边界。书种和耐久经主手装备同步。战斗目标、塔目标和凋灵侧头目标的运行时实体 ID 重载后重选。云的等待和颜色供客户端粒子读取。ManaOrbRenderer 使用 VALUE 和 ENTROPY 选择现有图集区域，闪烁节奏为近似实现，显示效果待核。
4. NexudiumServer 登录时，目录无变化则只发给登录者，新建队伍时广播给所有玩家。显式赋主建队、删除或清空目录后，通过独立于存盘脏标记的待同步标志在服务端 tick 末合并广播。NexudiumSync 每页至多 1024 队伍，空目录也发一页。客户端收到末页后替换目录，断开时清空。未核实 COMMON 配置在不同主机上的一致性。村民交易另走菜单，物品组件的网络同步与实体元数据分开。

## 静态复核与边界

- 检查 174 份主源码中的直接导入、同步字段声明与初始化、保存和读取方法及父类调用。44 个文件声明实体写入，43 个声明读取。StormBoss 写 Growth、GrowthHealth，EntityWitherStorm 和 EntityCommandBlockWither 分别读取成长值并恢复储备。临时分体依赖本体重建。
- 检索旧 Forge 和 AgeOfMinecraft 包、DataParameter、EntityDataManager、NBTTag 系列、旧实体保存方法、isRemote、setDead、setRegistryName、旧物品标签方法等，未发现所查旧 API 的活动调用。FriendlyFuse 的 getEntityData 属于现代接口。未发现公共类直接导入客户端、Baubles 或 Curios，未发现缺失的项目内直接导入。此范围不覆盖反射字符串或全部外部方法签名。
- 引用依据包括 [1.21.1 映射](https://mappings.dev/1.21.1/)、NeoForge 21.1.268 的 IItemExtension 与 ItemEntity 补丁。旧原版编号交叉核对 [1.12 数据目录](https://github.com/PrismarineJS/minecraft-data/tree/master/data/pc/1.12)中的 blocks、items、effects 和 enchantments。模组编号不按当前注册顺序猜测。
- 保留第 46 批工作区现状。本批未重新核销资源表。未运行 Gradle、编译、测试、打包或游戏，未提交或推送。旧世界转换、多人首次追踪与重连、跨维度及专服运行效果均未经实机验证。
