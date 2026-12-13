# A0 · 资源清单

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
