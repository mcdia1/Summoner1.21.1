# A0 · 资源清单

> 第 48 批实包包含 787 份资源，其中有授权范围内的 192 张图片。sounds.json 提供 54 个原版事件映射，无独立音频。以下为历次审计快照，第 46 批尚未逐项更新旧表。实包明细见[构建记录](BUILD_REPORT.md)。

[逐文件清单](audit/resources.tsv)记录上游路径、已解析引用、格式、建议目标、转换要求、阻塞风险、状态与 SHA-256。路径相对于 src/main/resources。850 个上游文件均有记录，归一化后未发生目标路径碰撞。引用列的破折号表示未静态关联，不能据此删除文件。原资源未复制。mcmod.info 以现代元数据取代，其余为 WAITING_RESOURCE。源码和模组元数据已通过现阶段编译检查，未导入美术或运行游戏。

| 原始路径或 ID | 引用入口 | 类型及数量 | 目标路径 | 转换要求 | 阻塞判断 | 状态 |
|---|---|---|---|---|---|---|
| mcmod.info | EngenderMod | 1 份元数据 | META-INF/neoforge.mods.toml | 校准版本与依赖 | 加载必需 | REPLACE |
| engendermodlogo.png | 旧版元数据 | PNG 1 | 根目录，待核对 | 核实授权与元数据 | 暂不引用 | WAITING_RESOURCE |
| assets/ageofminecraft/textures | renders、ETextures、EParticle | 193 文件，含动画元数据 | 保留命名空间 | 检查 UV、透明度、精灵和图集 | 显示及加载待验 | WAITING_RESOURCE |
| sounds.json、sounds | ESound | 1 JSON、141 OGG | assets/ageofminecraft/ 下 | 事件与路径统一小写，复查流式音乐 | 声音加载待验 | WAITING_RESOURCE |
| models、blockstates | EItem、EBlock | 226 模型，含 sphere.obj，4 方块状态 | 原资产目录 | 重审物品谓词、元数据变体、OBJ 支持 | 模型加载待验 | WAITING_RESOURCE |
| lang | TranslateUtil | 2 份 lang | lang/de_de.json、lang/en_us.json | 转换编码、键、格式参数 | 翻译待验 | WAITING_RESOURCE |
| recipes、loot_tables、advancements | 融合系统、ELoot、ESetup | 174、93、14 份 JSON | data/ageofminecraft/ 下的 recipe、loot_table、advancement | 迁出 assets，使用单数目录和新版 schema | 数据加载待验 | WAITING_RESOURCE |

## 已定位的缺口

* [构造位置](audit/locations.tsv)含 268 处 ResourceLocation 或 ModelResourceLocation。121 处为原版纹理，需要对照 1.21.1 路径。58 处模组贴图引用可定位，47 处引用找不到同路径文件。另有 26 处标识符和 16 处动态构造，须结合调用方验证。
* [未匹配清单](audit/unmatched.tsv)按路径去重后有 47 个候选，含 44 个 anti 贴图、两个物品模型引用的贴图和 chaosguardiantheme.ogg。该音频被三个事件引用。计数包含不同来源，同一文件可有多个引用。上游路径不存在不代表所有玩家都会触发该分支。
* [声音对照](audit/sounds.tsv)逐行关联 78 个注册和 sounds.json 的 70 个事件。忽略大小写后有 68 项交集，10 个注册缺定义，反向有 battleStart、sansTalk 未对应 ESound。迁移不能仅改扩展名或无条件生成空事件。
* 物品模型路径按注册 ID 关联，原始渲染查找还涉及 getUnlocalizedName、元数据和模型谓词。ETextures 动态构造纹理，层与幻象可切换模型或贴图。动态路径在位置表以花括号表示。实体对应的直接模型与层见[实体表](audit/entities.tsv)。仍需逐项确认随机变体、继承、自定义粒子与程序生成的几何。
* 旧代码的一参数 ResourceLocation 默认使用 minecraft 命名空间，含触发器 spawn_mob、convert_mob 和物品谓词 percent、carrying。迁移前需与数据文件双向核对。建议 ID 使用原名小写，保留历史拼写，并记录重映射。

## 41 · 当前对账

上文和 resources.tsv 是基线快照。[当前逐文件结果](audit/resource_status.tsv)用 source 连接原 SHA、引用与转换要求。第 44 批补入 14 个进度后，850 项中迁移 154、替代 218、排除 10、等待 468。等待包含 192 张图、141 段音频和 1 份声音定义，以及 134 份暂不能直接加载的旧数据。后者是 41 个配方和 93 张战利品表，需确认等级、矿辞、条件与函数。不能用原版回退推断已获素材许可。

- 两份语言按英语 ASCII、德语 ISO-8859-1 解码，现有语言键优先。同名重复德语 1 处、英语 2 处采用首个值。保留当前中文译文，缺键走英语回退。
- 模型和方块状态只接入现存注册。carrier 的 6 个档位、两种收集器各 5 个档位使用 ageofminecraft 谓词。guard_block 和 mob_spawner_spc 用原版方块模型。两个动画元数据保留帧序和 blur，未取得图像前无法检查帧数、UV、透明或图集动画。粒子用 minecraft:portal。sphere.obj 和未绑定旧模型排除。
- 133 个工作台配方迁到单数 recipe 目录。明确的原版矿辞材料先按原版物品或对应标签替代，跨模组矿辞兼容仍有差异。等级条件不能丢弃，seed、foodMeat 候选未凭空扩充。enchanted golden apple 路径用下划线，唯一大写特殊目录为 META-INF。归一目标无碰撞。已迁移和替代路径均存在，静态模型引用未发现缺失的本地子模型。上游 unmatched.tsv 47 个历史候选仍保留。
