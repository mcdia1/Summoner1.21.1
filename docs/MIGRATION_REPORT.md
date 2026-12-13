# A1 · 源码迁移进度

目标包为 `io.github.mcdia1.engender`。按职责重新编写注册层，保持模组 ID、注册名与旧数据含义。以下仅覆盖 A1 的入口，未导入任何 1.12.2 源文件、资源或第三方库。具体使用许可见[基线](BASELINE.md)。

| 原入口或证据 | 现代位置 | 本批覆盖 | 状态 |
|---|---|---|---|
| EngenderMod:40–96、CommonProxy | EngenderMod、registry/EngenderRegistries | @Mod 与 mod 事件总线。旧 FML 生命周期中的事件、网络和 GUI 待独立移植 | IN_PROGRESS |
| registry/ESound:90–175 | registry/EngenderSounds | 78 个 SoundEvent 注册，名称按[对照表](audit/sounds.tsv)小写化，变量名按事件名生成。使用可变距离，避免类初始化时解引用 Holder | PORT_DONE_UNVERIFIED（仅注册） |
| EntityFriendlyCreature:174–180、329–345 | registry/EngenderAttributes | 六个自定义属性默认 9、范围 1–100，fittness 默认 1、范围 0.01–Double.MAX_VALUE。七项均启用同步。保留原属性名 engender.* 作为描述键，注册路径为 ageofminecraft 下的短名 | PORT_DONE_UNVERIFIED（仅注册） |
| EngenderEventHandler:458–463 | registry/EngenderGameRules | friendlyFire、disableExpItemDrops、disableCorpses 均默认 false。延至 common setup 主队列注册，复用已有同名布尔规则 | PORT_DONE_UNVERIFIED（仅注册） |
| EEntity 与属性绑定 | EngenderRegistries.registerLiving | 延迟注册和 EntityAttributeCreationEvent 配对。未注册实体，调用方须为每个实体提供自己的工厂和属性 | IN_PROGRESS |
| EBlock、EItem、ETab、EEffect、ESetup、EParticle、融合系统 | EngenderRegistries | 仅建立注册表入口，包括方块、物品、数据组件、标签页、方块实体、菜单、粒子、效果、药水、配方类型和序列化器、进度触发器 | IN_PROGRESS |

## 仍须核实

* 上游在实体加入时检测游戏规则。新方案在加载世界前注册，避免在每次加入时重复修改全局表。同名非布尔规则冲突会暴露注册错误，未做模组组合测试。友军判定、掉落和尸体处理须随实体事件接入。
* 属性注册后才能构造每种生物的 AttributeSupplier。原有跟随范围、击退抗性与力量关系、属性修饰器、成长及 NBT 均留在 A3。尚未把默认数值绑定给任何生物。
* 声音条目只声明事件。缺少音频、声音定义、播放端与音乐仲裁，见[资源缺口](RESOURCE_MANIFEST.md)。不推断所有声音可播放。
* 没有触发器实例、菜单、模型、实体或粒子提供者。现阶段无客户端类，后续须在物理客户端绑定渲染入口。附魔与战利品需按 1.21.1 的数据注册方式处理。
* [实体表](audit/entities.tsv)中 69 项均待迁移，198 个独立物品和两种方块也尚未实现。A2 先核查 MAC 的契约与许可，再按 A3/A4 分批处理。
