# Engender × Draconic Evolution 1.21.1 NeoForge 联动开发方案

> 状态：双仓库静态源码核查及开发设计，未实现联动、未编译、未打包、未启动游戏。本文新增内容是候选需求而非已经存在的功能。除兼容性修复外，新增装备、能源兑换、召唤强化及数值均需按后续需求确定。

## 1. 固定核查基线

- [Summoner1.21.1 main @ c262d64](https://github.com/mcdia1/Summoner1.21.1/tree/c262d64254c90cf19b584a2b5f0e5c45c585b989)：Engender 移植版 0.8.5-indev.3，Minecraft 1.21.1，NeoForge 21.1.268，Java 21，mod ID `ageofminecraft`；ModDevGradle 2.0.150。当前仓库已经有开发版构建产物，但 README 明确尚未进入游戏验证。
- [Draconic Evolution 1.21 @ 6251e32](https://github.com/Draconic-Inc/Draconic-Evolution/tree/6251e32bc93eb4bfcd910236ec1eaa6546516229)：分支名称 1.21，实际 Minecraft 1.21.1，NeoForge 构建基线 21.1.72，Java 21，基础版本 3.1.4（发布构建号另附），mod ID `draconicevolution`。API 在其主 JAR/源码中。
- 源码配置：[Summoner build.gradle](https://github.com/mcdia1/Summoner1.21.1/blob/c262d64254c90cf19b584a2b5f0e5c45c585b989/build.gradle)、[Summoner gradle.properties](https://github.com/mcdia1/Summoner1.21.1/blob/c262d64254c90cf19b584a2b5f0e5c45c585b989/gradle.properties)、[DE build.gradle](https://github.com/Draconic-Inc/Draconic-Evolution/blob/6251e32bc93eb4bfcd910236ec1eaa6546516229/build.gradle)、[DE gradle.properties](https://github.com/Draconic-Inc/Draconic-Evolution/blob/6251e32bc93eb4bfcd910236ec1eaa6546516229/gradle.properties)、[DE neoforge.mods.toml](https://github.com/Draconic-Inc/Draconic-Evolution/blob/6251e32bc93eb4bfcd910236ec1eaa6546516229/src/main/resources/META-INF/neoforge.mods.toml)。
- DE 强制依赖 Brandon's Core（源码配置 3.2.1.+）与 CodeChickenLib（4.6.1.+，清单范围上限 5.0.0）；Curios、JEI 等按实际功能独立核查，不设为 Engender 必需依赖。不得用旧 1.12.2 Forge / Baubles 接口。实际发布 JAR 的版本和 Maven 可解析性必须先确定，不能把 3.1.4 当成已发布的完整坐标。

## 2. 两仓库现有入口与联动范围

路径以双方各自 `src/main/java` 下包名 `io.github.mcdia1.engender`（E）和 `com.brandon3055.draconicevolution`（D）为基准。

| 优先级 | 联动项目 | Engender 已有入口 | DE 已有入口 | 结论 |
|---|---|---|---|---|
| P0 | 可选依赖与缺席运行 | E/EngenderMod、config/EngenderConfig、构建和 TOML | D/api/DraconicAPI、DE mod ID | 可设计接入；需验证类加载隔离 |
| P0 | 普通战斗、护盾、不死保护 | E/combat/FriendlyDamage、entity/base/EntityFriendlyCreature、entity/effect/EffectRay、entity/tier6/EntityCommandBlockWither | D/handlers/ModularArmorEventHandler、api/modules/entities/ShieldControlEntity、UndyingEntity | 普通 hurt 路径有共同事件；必须审计直删实体路径 |
| P1 | 融合合成配方 | E/registry/EngenderItems、item/FusionItem、item/SummonItem | D/api/crafting/IFusionRecipe、FusionRecipe、DraconicAPI | 可通过有条件数据配方实现 |
| P1 | OP/FE 供能及融合机供电辅助 | E/block/FusionBlockEntity、FusionRecipes、item/ManaCollector | D/init/CapabilityData、api/modules/lib/ModularOPStorage、blocks/tileentity/TileEnergyPylon、Brandon's Core IOPStorage | 可新增明确能源桥接；两边能源本身不等价 |
| P2 | 友军可装备龙之进化装备 | E/entity/base/EntityFriendlyCreature、combat/FriendlyDamage、registry/FriendlyEntities | D/items/equipment/IModularItem、IModularEnergyItem、integration/equipment/EquipmentManager | 试点原版装备槽；不能假定所有召唤生物自动适用 |
| P2 | 龙之模块化召唤/指挥装备 | E/item/OrderItem、registry/EngenderItems | D/api/capability/ModuleHost、ModuleProvider、D/init/DEModules、D/api/modules/ModuleTypes | 新增可选功能，需注册能力、数据持久化及 UI 验证 |
| P3 | 龙系、凋灵及凋灵风暴强化 | E/entity/tier5/EntityEnderDragon、EntityWither、tier6/EntityWitherStorm、EntityCommandBlockWither、StormBoss | D/api/modules/entities/ShieldControlEntity、UndyingEntity、D/init/DEDamage | 建议作为独立强化路径，默认关闭；禁止直接重写原 Boss 机制 |

## 3. 可选联动架构

保持 Engender 主模组不要求安装 DE，仅在 DE 已加载时启用适配。建议包结构：

```text
io/github/mcdia1/engender/compat/draconicevolution/
  DraconicCompatBootstrap.java
  DraconicBridge.java
  DraconicIntegration.java
  DraconicCombatBridge.java
  DraconicEnergyBridge.java
  DraconicEquipmentBridge.java
  DraconicModuleBridge.java
  DraconicRecipeSupport.java
```

这些是拟新建文件，不是当前目录已有类。项目现有 compat 主要负责旧档转换，不改其逻辑。Bootstrap/公共桥接签名只使用 Minecraft、NeoForge 与本模组类型；含 DE / Brandon's Core 类型的实现延迟加载，在 ModList.get().isLoaded("draconicevolution") 成立之后初始化。不得从公共类静态字段、父类/接口、自动事件订阅或客户端初始化提前解析可选类型。加载顺序与事件监听时机分别核对；无 DE 时采用明确无联动实现，不吞掉真实 LinkageError 假装兼容。

构建设计：在 build.gradle 中为经验证的具体 DE/BCore/CCL 版本配置必要 Maven 仓库，并选择符合 ModDevGradle 2.0.150 的编译期可选依赖及独立联动测试运行配置。DE 发布 group/artifact 源码为 `com.brandon3055.draconicevolution:Draconic-Evolution`，version 格式 `1.21.1-3.1.4.<build>`；官方发布仓库线索见 DE build.gradle 中 nexus.covers1624.net。不要写未确认的版本号、禁止动态 + 作为最终锁定版本。DE TOML 声明 optional、AFTER、BOTH 及经过测试的版本范围；BCore/CCL 由 DE 自己的必需依赖约束，所有测试环境按实际发布依赖补齐。不把第三方类、资产、JAR 打包进 Engender。只在新增公开 API 证据不足时考虑适配内部实现，避免反射私有字段和直接改写 DE。

## 4. P0 战斗与护盾兼容

### 4.1 已证实的事件链
- Engender [FriendlyDamage.java](https://github.com/mcdia1/Summoner1.21.1/blob/c262d64254c90cf19b584a2b5f0e5c45c585b989/src/main/java/io/github/mcdia1/engender/combat/FriendlyDamage.java) 监听 LivingIncomingDamageEvent（友伤、训练、难度、英雄修正，部分攻击会触发对攻击者的额外玩家来源伤害）和 LivingDamageEvent.Pre（训练和体能缩放）。
- Engender [EntityFriendlyCreature.java](https://github.com/mcdia1/Summoner1.21.1/blob/c262d64254c90cf19b584a2b5f0e5c45c585b989/src/main/java/io/github/mcdia1/engender/entity/base/EntityFriendlyCreature.java) 的 doHurtTarget 走 victim.hurt；hurt 自身还有英雄免疫、所有者及伤害有效性检查。不能未经验证地调整这些规则。
- DE [ModularArmorEventHandler.java](https://github.com/Draconic-Inc/Draconic-Evolution/blob/6251e32bc93eb4bfcd910236ec1eaa6546516229/src/main/java/com/brandon3055/draconicevolution/handlers/ModularArmorEventHandler.java) 在 LOW 监听 LivingIncomingDamageEvent、LivingDamageEvent.Pre；HIGHEST 监听 LivingDeathEvent。先检查 UndyingEntity，再由 ShieldControlEntity 处理伤害。装备筛选还依据 IModularItem.isEquipped。
- 因此常规攻击优先保持原生 hurt 和事件链；不手动再次调用 DE 的 tryBlockDamage/tryBlockDeath。不得把 blocked/canceled 当作成功击杀。核对护盾消耗、训练经验、击杀归属、英雄减伤、吸收生命及攻击者额外伤害是否发生一次，事件优先级仅在测试证实需要时调整。

### 4.2 需要明确修复/决定的兼容缺口
| Engender 位置 | 当前行为 | 兼容方案 |
|---|---|---|
| [EffectRay.tick](https://github.com/mcdia1/Summoner1.21.1/blob/c262d64254c90cf19b584a2b5f0e5c45c585b989/src/main/java/io/github/mcdia1/engender/entity/effect/EffectRay.java) | 先 hurt；特定非友军、非 Boss Mob 在存活且血量 ≤80 时还可能 target.discard() | 对 DE 保护目标不得以 discard 绕过护盾/死亡事件。区分普通 Mob、保护装备持有者和 Guardian，候选方案改为受正常伤害及死亡事件约束的效果；保留无 DE 时原行为，直删语义变化需明确 |
| [EntityCommandBlockWither](https://github.com/mcdia1/Summoner1.21.1/blob/c262d64254c90cf19b584a2b5f0e5c45c585b989/src/main/java/io/github/mcdia1/engender/entity/tier6/EntityCommandBlockWither.java) 吞噬 | 对符合现有筛选的受害者 victim.discard() 后 absorb | 保护单位不能因吞噬而绕过事件；未实际死亡不能增加成长或血量，联动判定与一次性奖励必须原子化 |
| EntityWither.aiStep | 存在 Float.MAX_VALUE 的 hurt | 保留技能原逻辑前提下测试极大值、护盾及死亡保护，避免溢出、NaN 或将所有致死伤害强转 bypass |
| EntityWitherStorm / StormBoss | 特殊伤害筛选、增长与额外生命 reserve | 不以 setHealth 覆盖 reserve；验证受伤、成长、拆分、载入与多部件一致性 |
| CleaverItem.interactLivingEntity | 对特定目标使用高倍生命值伤害，友军存在 starve 来源 | 保留既有条件；明确目标受护盾保护时的行为，不新增无条件处决 |
| 旧版 EntityEvoker 的 shieldTime 反射 | 仓库 docs/DEPENDENCY_REPORT.md 已标 BLOCKED，当前 EntityEvoker 施法路径不是旧反射 | DE ShieldControlEntity 有 getShieldPoints/getShieldCapacity/getShieldCoolDown/setShieldCoolDown 等，但冷却不是清盾。禁止把旧盾字段映射为 setShieldCoolDown(0)。若增加破盾技能，先确认具体公开 API、平衡与阵营规则，再独立实现 |

DE [DEDamage.java](https://github.com/Draconic-Inc/Draconic-Evolution/blob/6251e32bc93eb4bfcd910236ec1eaa6546516229/src/main/java/com/brandon3055/draconicevolution/init/DEDamage.java) 提供科技等级对应的箭矢伤害、Guardian 伤害与 DRACONIUM/WYVERN/DRACONIC/CHAOTIC 等伤害标签。普通 Engender 攻击不应冒用 DE 守护者、箭矢或 generic_kill 伤害。若设计新科技攻击，使用自己的合法注册 DamageType 和审计后的标签策略，检查 DE getDamageLevel 对攻击者与装备的判定。混沌 Guardian 的特有战斗阶段与水晶保护需另行读源码并测试，不预设可驯服、可召唤或可直接处决。

## 5. P1 配方和材料接入（推荐率先实施）

DE [DEContent.java](https://github.com/Draconic-Inc/Draconic-Evolution/blob/6251e32bc93eb4bfcd910236ec1eaa6546516229/src/main/java/com/brandon3055/draconicevolution/init/DEContent.java) 注册了 draconicevolution:fusion_crafting 序列化器与配方类型。真实模板 [chaotic_core.json](https://github.com/Draconic-Inc/Draconic-Evolution/blob/6251e32bc93eb4bfcd910236ec1eaa6546516229/src/main/generated/data/draconicevolution/recipe/components/chaotic_core.json) 具有 type、catalyst、ingredients（每项 ingredient / consume）、result（id/count）、techLevel、totalEnergy，不能沿用 1.12 JSON 格式。

核实的 DE 物品：
- draconicevolution:draconium_ingot、awakened_draconium_ingot、wyvern_core、awakened_core、chaotic_core、chaos_shard、wyvern_capacitor、draconic_capacitor、chaotic_capacitor。
- 原版通用标签：c:ingots/draconium、c:ingots/draconium_awakened（以 DE 生成的数据标签为准）。

Engender 已注册的候选结果：
- ageofminecraft:fusionenderdragon / enderdragon
- ageofminecraft:fusionwither / witherboss
- ageofminecraft:fusionwitherstorm / witherstorm
- ageofminecraft:mana_collector、entropy_collector、infinite_well_spring、commandingstaff、summoningstaff、heromaker、last_chance、diamond_cleaver。

首批建议：以融合材料 fusionenderdragon、fusionwither 或高阶召唤装备的候选升级为目标；不修改既有召唤物品 ID、默认配方与世界存档，不直接新增绕过原召唤时间/法力/熵成本的成品配方。独立配方 ID 下使用 1.21.1 NeoForge mod-loaded 条件；验证配方条件在 DE 缺席时先于未知 serializer/ingredient 解析。不确定时采用仅安装 DE 时加载的兼容数据包。建议位置 `data/ageofminecraft/recipe/compat/draconic/`。材料数量、科技等级及能耗为后续平衡项，不擅自锁定。JEI 显示、数据包重载、输出栈组件与注入器消耗均需测试。

**注意：** Engender [FusionRecipes.java](https://github.com/mcdia1/Summoner1.21.1/blob/c262d64254c90cf19b584a2b5f0e5c45c585b989/src/main/java/io/github/mcdia1/engender/block/FusionRecipes.java) 是固定 Map，输入 FusionItem、输出 SummonItem；它不是 DE 的 RecipeType。DE Fusion JSON 不会自动加入 Engender 融合机；如果要在 Engender 机器内使用 DE 材料，需新增自己的有条件配方查询与 UI 逻辑。

## 6. P1 FE / OP 与 Mana、Entropy

Engender [FusionBlockEntity.java](https://github.com/mcdia1/Summoner1.21.1/blob/c262d64254c90cf19b584a2b5f0e5c45c585b989/src/main/java/io/github/mcdia1/engender/block/FusionBlockEntity.java) 是三槽 Container：FusionItem、ManaCollector、输出；Mana 上限 2,000,000，Entropy 上限 20,000。serverTick 从 ManaCollector 分别扣取两通道余额，满足配方后才消耗材料并生成结果。现有 NBT 与菜单同步使用 Mana/Entropy/CookTime 等，不得另造一套余额覆盖旧值。
[ ManaCollector.java](https://github.com/mcdia1/Summoner1.21.1/blob/c262d64254c90cf19b584a2b5f0e5c45c585b989/src/main/java/io/github/mcdia1/engender/item/ManaCollector.java) 通过 CUSTOM_DATA 保存余额，charge/drain 返回实际接受/扣除数量。两者是不同资源；EntityFriendlyCreature.getEnergy/setEnergy 又是生物体力，不应与 RF/FE/OP 混同。

DE [CapabilityData.java](https://github.com/Draconic-Inc/Draconic-Evolution/blob/6251e32bc93eb4bfcd910236ec1eaa6546516229/src/main/java/com/brandon3055/draconicevolution/init/CapabilityData.java) 在其自家模块化装备上注册 CapabilityOP.ITEM 和 Capabilities.EnergyStorage.ITEM；[TileEnergyPylon.java](https://github.com/Draconic-Inc/Draconic-Evolution/blob/6251e32bc93eb4bfcd910236ec1eaa6546516229/src/main/java/com/brandon3055/draconicevolution/blocks/tileentity/TileEnergyPylon.java) 向外提供 OP 能力，IOPStorage 长整型。核实的方法有 receiveOP(long,boolean)、extractOP(long,boolean)、getOPStored、getMaxOPStored。普通 FE 使用 NeoForge Capabilities.EnergyStorage 的 int 接口，不能截断 OP 长整型。

推荐新增独立桥接设备或融合机的可选供能接口：优先接受 FE，若装 DE 再提供长整型 OP 接入。不要直接操作 TileEnergyCore 的内部 energy 字段。首版建议电能只辅助加工进度，不替代 Mana/Entropy；可选单向 OP→Mana 兑换须默认关闭，定义正整数兑换率、每 tick 传输限制、容量及不可重复结算，不开放无成本双向套利或默认生产 Entropy。simulate 后实际提取，按实际提取值结算，边界使用 long 和安全运算，装满、卸载、拆除、断电、源变化及存档失败的行为须明确。服务端唯一权威；必要 UI 同步增加新槽位而非破坏旧数据。

## 7. P2 装备、模块及友军适配

DE [DECapabilities.java](https://github.com/Draconic-Inc/Draconic-Evolution/blob/6251e32bc93eb4bfcd910236ec1eaa6546516229/src/main/java/com/brandon3055/draconicevolution/api/capability/DECapabilities.java) 提供 getHost(ItemStack) / Host.ITEM 和 Module.ITEM。
[ModuleHost.java](https://github.com/Draconic-Inc/Draconic-Evolution/blob/6251e32bc93eb4bfcd910236ec1eaa6546516229/src/main/java/com/brandon3055/draconicevolution/api/capability/ModuleHost.java) 为 AutoCloseable，支持 getModuleData、getEntitiesByType、getModuleEntities、getHostTechLevel、addModule/removeModule、checkAddModule、markDirty、save/close；写入要遵循宿主生命周期与 ModuleContext，不缓存旧 ItemStack 的 host，不直接编辑内部列表。
[DraconicAPI.java](https://github.com/Draconic-Inc/Draconic-Evolution/blob/6251e32bc93eb4bfcd910236ec1eaa6546516229/src/main/java/com/brandon3055/draconicevolution/api/DraconicAPI.java) 的 addModuleProvider(modid) 让自定义模块纹理加入模块图集，需在联动构造/注册阶段调用；它不是完成模块注册的替代方法。DE 使用 `draconicevolution:modules` 自定义 Registry（DEModules.MODULE_KEY）。模块注册、对应 Item、ModuleCategory、codec 与 atlas 均需实际接入。TechLevel 来自 Brandon's Core（DRACONIUM、WYVERN、DRACONIC、CHAOTIC）。

### 7.1 现有装备实装
先试点能够接受装备的友军，如僵尸、骷髅等。用正常装备槽保存真实 ItemStack，调用 DE 原有能力及伤害事件；验证持有者死亡掉落、召唤归属、主副手/胸部装备、换装、保存/读取、传送，且无重复 Tick 或能量双扣。核实 [EquipmentManager.java](https://github.com/Draconic-Inc/Draconic-Evolution/blob/6251e32bc93eb4bfcd910236ec1eaa6546516229/src/main/java/com/brandon3055/draconicevolution/integration/equipment/EquipmentManager.java) 和 [ModularArmorEventHandler.java](https://github.com/Draconic-Inc/Draconic-Evolution/blob/6251e32bc93eb4bfcd910236ec1eaa6546516229/src/main/java/com/brandon3055/draconicevolution/handlers/ModularArmorEventHandler.java) 对普通 LivingEntity、玩家特有逻辑、Curios 插槽的约束。装备一件 DE 胸甲不代表所有非玩家实体的护盾、飞行、不死都已可用。

### 7.2 专用新装备与模块（可选后续）
候选：龙能召唤法杖、龙能指挥法杖、召唤物增幅模块、护盾支援模块；先设计消耗与权限，不立即建立重复物品。原 OrderItem 仍负责召唤、指挥与主人校验。DE IModularItem / IModularEnergyItem 提供 instantiateHost、instantiateOPStorage 等入口；DE 自身 CapabilityData 遍历的是 DEContent/DEModules 的注册项目，Engender 自己的自定义 Item 不会自动得到能力，必须在自家 mod bus RegisterCapabilitiesEvent 注册对应 Host、OP、FE 能力及必要的模块提供者，同时遵循初始化事件 ModularItemInitEvent / ModularEnergyItemInitEvent。
DE ItemData 使用 DATA_COMPONENT 类型 module_entities、config_properties、modular_energy_capability、tech_level，保存与网络 codec 必须遵循 1.21.1。既有 Engender 法杖等级数据保留；不要把两边等级或能量字段同名覆盖。未安装 DE 时既有物品可正常使用，新功能必须明确降级；新增可选物品的注册表及移除 DE 后残留数据策略需先验证，避免世界缺失映射。

## 8. P3 Boss 与召唤物扩展

优先保护原友军末影龙、凋灵、凋灵风暴的战斗行为，再按用户确认设计新科技强化：
- 以 DE 材料作为强化消耗，分别为 WYVERN、DRACONIC、CHAOTIC；使用 Engender 自己的附加数据/同步，保留原 ID、成长、部件、OwnerUUID 与召唤物等级，不把科技层级直接当作 Engender LevelIndex。
- 普通护盾与不死保护通过适配层验证；大型 Boss 若无装备槽，可设计本模组自己的能量/护盾状态，不直接伪造 DE 装备上下文。
- 沿用 StormBoss.reserve、EntityWitherStorm 的阶段与多部件管理，禁止在每个子部件重复充能、扣盾、死亡奖励。
- DE Guardian 不属于 Engender 原版召唤末影龙；两者实体类型和战斗状态独立。新增召唤 Guardian 或混沌版 Boss 是单独功能需求，需另行检查注册/维度/掉落/阶段，不在首轮默认实施。

## 9. 开发批次与验收标准

| 批次 | 改动目标 | 验收 |
|---|---|---|
| 01 | 锁定实际 DE、BCore、CCL 版本；可选依赖隔离 | 独立 Engender 和装 DE 两种客户端/专服启动；无 ClassNotFoundException；确认 DE 未被内嵌 |
| 02 | 战斗事件、护盾及不死回归 | 友伤关闭/开启、训练、主人伤害、普通伤害、护盾满/空、吸收、不死充能/冷却、直删路径、不同难度；无异常重复扣费、奖励及击杀 |
| 03 | 有条件跨模组融合配方 | 缺 DE 不报未知序列化器；完整依赖下配方显示、注入器等级、能源与材料扣费、产出；重载正常 |
| 04 | FE/OP 接口及可选能源辅助 | simulate 与 execute 一致；0、满、极大值、断电、区块卸载、重启及供能竞争；无溢出与无限能量 |
| 05 | 普通友军真实装备试点 | 非玩家的模块化装备、主副手/防具、攻击及死亡、装备持久化、饰品装卸（有 Curios 才测） |
| 06 | 可选自定义模块与高级装备 | 注册表、图集、GUI、组件 codec、多人同步、装备升级与模块安装限制；无重复模块 |
| 07 | 经确认的 Boss 强化及平衡 | 龙、凋灵、凋灵风暴多部件、成长与保护、主人与阵营、跨维度、拆分及存档回归 |
| 08 | 最终交付回归 | 无 DE、DE 全依赖、可选 JEI/Curios 组合；备份旧世界，以相同客户端/服务端版本验证，记录缺陷与依赖锁定版本 |

各批次必须分离改动，先静态审查再在明确授权下逐批运行编译/测试/游戏。测试未运行不能标 VERIFIED。不得擅自替换 dist 中既有 jar。本次仅新增本文，不修改 build.gradle、gradle.properties、neoforge.mods.toml、README、原有 Java、资源或发布产物。

## 10. 结论

最容易落地的是条件化融合配方和正常战斗兼容；能源桥接需要明确 OP/FE 与 Mana/Entropy 的边界；非玩家装备、模块接口和 Boss 强化属于新增系统。建议先完成 P0/P1 后再评估 P2/P3，避免在现有移植版回归尚未确认前一次性引入复杂依赖。上述设计是静态审查，未证明二者已经能够稳定联机运行。
