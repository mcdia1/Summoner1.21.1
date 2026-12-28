# Engender × 龙之进化 · 混沌守卫专项联动

适用 Minecraft 1.21.1、NeoForge 21.1.x、Java 21。本文保留专项设计与验收标准。0.8.5-indev.6 已实现首版联动，实机验证待完成，见[实现范围、初始参数与手测清单](CHAOS_GUARDIAN_BUILD.md)。基线为 [Summoner 2974307](https://github.com/mcdia1/Summoner1.21.1/tree/297430712f9fe7af7978575cb3f553a63453cc85) 与 DE 1.21 分支 6251e32。发布包测试以仓库现用 DE 3.1.4.633 为起点，分支源码与发布包差异需复核。

关联文档见[联动总方案](DRACONIC_EVOLUTION_COMPATIBILITY.md)和[已完成的骑乘与联动工作](RIDING_AND_DRACONIC.md)。沿用 [DraconicCompat 与 DraconicIntegration](../src/main/java/io/github/mcdia1/engender/compat/draconicevolution)、现有可选依赖和融合机供能。既有测试结果不覆盖本专项。

## 1. 两条独立开发路线

| 范围 | 敌对混沌守卫 | 友军混沌守卫 |
| --- | --- | --- |
| 实体 | DE 已注册的 `draconicevolution:draconic_guardian` | 拟新增 `ageofminecraft:chaosguardianhelpful` |
| 归属 | DE 混沌岛与战斗管理器 | Engender 玩家 UUID、队伍与指令 |
| 战斗 | 保留水晶、阶段免疫、部位减伤和原有奖励 | 独立飞行、技能、护盾和成长 |
| 获取 | 保留原有遭遇 | 建议使用混沌材料融合后召唤 |
| 死亡 | DE 负责岛屿结算 | 仅走友军死亡路径，禁止生成岛屿奖励 |

两个方向可分别交付。优先验证友军参与混沌岛战斗的实际效果。禁止把正在战斗的 DE 守卫替换为友军、转移其 UUID 或清除战斗管理器。友军阶级暂建议 Tier 6，数值、可骑乘性与跨维度召回均待平衡确认。

## 2. 敌对守卫的伤害判定

[GuardianFightManager](https://github.com/Draconic-Inc/Draconic-Evolution/blob/6251e32bc93eb4bfcd910236ec1eaa6546516229/src/main/java/com/brandon3055/draconicevolution/entity/guardian/GuardianFightManager.java) 维护守卫 UUID、战场中心、参与玩家及 14 个水晶位置。守卫水晶与岛中心混沌水晶是不同对象。前者影响战斗，后者在战斗完成时解锁。

1. 战场内仍有守卫水晶时，管理器拒绝对守卫的有效伤害。水晶自身根据失稳时间、攻击来源及混沌级穿盾配置决定受伤倍率。友军应协助清理威胁，避免持续向免疫目标释放高消耗技能。水晶属于普通 Entity，若增加水晶攻击指令，应单独进行目标和碰撞判断。
2. [DraconicGuardianEntity.attackEntityPartFrom](https://github.com/Draconic-Inc/Draconic-Evolution/blob/6251e32bc93eb4bfcd910236ec1eaa6546516229/src/main/java/com/brandon3055/draconicevolution/entity/guardian/DraconicGuardianEntity.java) 先检查阶段、命中冷却和战场，再处理护盾、生命伤害上限及部位减伤。当前源码以 500 限制进入护盾的伤害，以 100 限制溢出后的生命伤害，非头部另行衰减。以上是上游观察值，适配层不要再应用一遍。
3. 该方法仅在来源实体为玩家或伤害类型匹配 `DamageTypes.EXPLOSION` 时调用本体扣血路径。普通召唤物可能削减护盾，破盾后即使返回 true 也可能没有扣血。友军贡献记录应分别核对护盾差值、生命差值和实际死亡，避免仅凭 hurt 返回值发放击杀奖励。多单位同刻攻击要避免重复归因。
4. 首版保留 DE 的扣血限制，玩家负责最终生命伤害，军团承担破盾和支援。若后续要求军团独立击杀，另做可选兼容扩展，优先寻求 DE 上游公开扩展点。普通 NeoForge 受伤事件不保证能够介入上游提前返回的路径。不得伪造主人攻击、爆炸来源或直接扣血。
5. [战斗管理器的 processDragonDeath](https://github.com/Draconic-Inc/Draconic-Evolution/blob/6251e32bc93eb4bfcd910236ec1eaa6546516229/src/main/java/com/brandon3055/draconicevolution/entity/guardian/GuardianFightManager.java) 会设置击败状态、更新中心水晶并处理龙心。不得从友军死亡、收纳、卸载或召回调用该方法。对原守卫及其部件复查自然转化、吞噬、射线移除、收纳与极大伤害排除，沿用已有 DE 保护逻辑。

## 3. 友军实体与获取流程

以 [MultipartBoss](../src/main/java/io/github/mcdia1/engender/entity/base/MultipartBoss.java) 为基础，参考[友军末影龙](../src/main/java/io/github/mcdia1/engender/entity/tier5/EntityEnderDragon.java) 的飞行、部件更新与同步。DE 守卫继承 Mob，其 [StartPhase](https://github.com/Draconic-Inc/Draconic-Evolution/blob/6251e32bc93eb4bfcd910236ec1eaa6546516229/src/main/java/com/brandon3055/draconicevolution/entity/guardian/control/StartPhase.java) 使用战场中心、管理器和玩家目标列表。新友军走 Engender 的 EntityFriendlyCreature 继承链，独立管理战斗状态。

建议首版采用两步制作，沿用已完成的融合供能和召唤归属逻辑。

| 步骤 | 拟议实现 | 检查点 |
| --- | --- | --- |
| DE 融合 | 混沌核心作催化剂，混沌碎片、觉醒龙锭与末影龙融合材料作注入材料，产出 `ageofminecraft:fusionchaosguardian` | 使用独立配方 ID、CHAOTIC 等级与现有 mod_loaded 条件。数量和能耗待定 |
| Engender 融合 | 在 [FusionRecipes](../src/main/java/io/github/mcdia1/engender/block/FusionRecipes.java) 增加 fusionchaosguardian → chaosguardian 映射 | 同时注册 FusionItem 与 SummonItem。所需 Mana、Entropy 和时长须在融合机及存档上限内 |
| 召唤 | [SummonItem](../src/main/java/io/github/mcdia1/engender/item/SummonItem.java) 解析 chaosguardianhelpful，服务端设置主人 | 检查空间、维度、生成权限和入世结果，失败不消耗召唤物或发放经验 |
| 指挥 | 接入 [OrderItem](../src/main/java/io/github/mcdia1/engender/item/OrderItem.java) 与友军目标规则 | 跟随、驻守、召回、英雄化均校验权限。大型实体收纳待 UUID 与释放空间测试后开放 |

新 ID 均为设计建议。建议使新增实体和物品的注册定义在两种依赖环境下保持稳定，公共类只依赖 Engender 与平台类型。缺少 DE 时关闭获取及新召唤，已有友军保留归属和存档，使用本地基础行为与可用渲染资源。已持有的融合材料也应在机器配方查询处检查联动状态，避免仅关闭 JSON 后仍能加工。移除 DE 前后用存档副本验证。

## 4. 友军战斗与同步

- **索敌**。待命、跟随、驻守、接敌、蓄力、攻击、恢复依次按条件切换。释放前重新检查目标存活、同世界、距离、阵营和视线。目标消失或主人发出召回命令时中止蓄力，清除锁定。主人离线时保留 UUID，停止跨区追击。
- **攻击**。首版先完成俯冲和单目标能量弹，后续增加持续光束与范围冲击。每个实际受害者都要重新判断友伤规则，部件命中归并至父实体。地形破坏默认关闭。DE [LaserBeamPhase](https://github.com/Draconic-Inc/Draconic-Evolution/blob/6251e32bc93eb4bfcd910236ec1eaa6546516229/src/main/java/com/brandon3055/draconicevolution/entity/guardian/control/LaserBeamPhase.java) 的满蓄力分支直接修改生命值，友军光束建议用有限伤害和正常 hurt 流程，保留护盾、不死与死亡事件。
- **防御**。独立护盾由本体管理，受击先扣护盾，溢出部分只结算一次。恢复条件、上限与冷却可配置。禁止搜索或占用混沌岛水晶。区分友军护盾、生物体力及融合机 OP 余额。
- **同步**。服务端持有目标、冷却、伤害和归属。客户端同步阶段、起始刻、护盾和光束终点，负责插值与表现。永久保存数据版本、护盾、恢复冷却和必要的技能冷却。重新加载时清除失效目标和未完成攻击，防止重放。部件随父实体重建，不独立发奖或保存。
- **客户端**。独立注册渲染器，沿用本项目多部件同步方式。DE 渲染器依赖其实体类型，不能直接强转。可选客户端适配与专服隔离，验证缺 DE 时资源仍可加载。

## 5. 分批交付与验收

| 批次 | 交付范围 | 通过条件 |
| --- | --- | --- |
| CG-01 | 敌对守卫战斗回归 | 水晶存活、全部摧毁、有盾、无盾、头部和身体分别记录。比较玩家与友军命中结果，不能靠直删结束战斗 |
| CG-02 | 友军注册与生命周期 | 两种依赖环境均可载入。多人生成后仅一个本体，主人、部件、存档一致，死亡不改变任何岛屿状态 |
| CG-03 | 飞行与指令 | 两名不同队伍玩家验证跟随、驻守、换目标及召回，主人离线与目标跨维度后无持续追击 |
| CG-04 | 技能和护盾 | 取消蓄力、友伤关闭、多人同时攻击、多部件命中、重连及卸载均无重复扣血、扣盾或奖励 |
| CG-05 | 制作与进度 | 完整依赖下两步合成成功。缺 DE、材料不足、输出堵塞及召唤空间不足时不误扣资源 |
| CG-06 | 联机与存档 | 无 DE、有 DE 两套客户端与专服测试。验证重启、重新追踪、关闭联动和恢复依赖，记录版本、日志与未通过项 |

建议先运行仓库已有的默认测试及 `-PwithDraconic=true` 测试，再使用 draconicClient 和 draconicServer 验证实际战斗。关键验收场景为友军与敌对守卫同时存在，友军死亡后原战斗继续，敌对守卫正常战败后仅由 DE 结算一次。
