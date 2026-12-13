# A0 · 版本与边界

首次检查目标 `mcdia1/Summoner1.21.1` 的 `main` 为 `2821a00a614fa59704e53ed48d075e0adc9092a0`，只有 MIT LICENSE。工作树干净，未覆盖任何现有工程。独立浅克隆 [Mrbt0907/The-Engender-Mod](https://github.com/Mrbt0907/The-Engender-Mod) 的三个分支头，比较各自的 Git 树、构建配置和 wrapper。

| 上游分支 | 提交 | 工程版本 | Forge 14.23.5 | Java 文件 | 资源文件 | Access Transformer |
|---|---|---|---|---:|---:|---|
| [main](https://github.com/Mrbt0907/The-Engender-Mod/tree/5972042a900176ce118993269e047df818faf03a) | 5972042a900176ce118993269e047df818faf03a | 0.8.5-indev | 2838 | 425 | 850 | 未发现 |
| 1.12.2-0.8 | 5d1a9f4b30ca9a0d4a56f4009dc6adcc40116e1b | 0.8.6-indev | 2847 | 354 | 796 | ender_at.cfg，构建声明被注释 |
| 1.12.2-1.0 | f0a07fb193c387ee8f134aee0725d5892a327e23 | 1.0 | 2847 | 390 | 843 | engender_at.cfg，存在 FMLAT 声明，插值需核实 |

选用上游默认分支 main。它与指南列出的三大实体、MAC 和 LLibrary 调用审计范围吻合。其余两个分支提交时间更晚，但文件集合、依赖与访问配置不同，不混用。比较限于三份快照，未追溯所有历史提交。

三个分支均针对 1.12.2，使用 ForgeGradle 2.3-SNAPSHOT 和 Gradle 2.14。main 使用 Java 8、snapshot_20171003、组名 net.minecraft.AgeOfMinecraft、归档名 Engender_Mod。EngenderMod 的版本与 build.gradle 一致，mcmod.info 仍为 0.7 Pre Release 2，保留前两处的版本基准。新包应离开 net.minecraft 命名空间。旧版构建依赖 JCenter 和旧 HTTP 等仓库，未执行旧脚本。

## 权利和交付范围

[上游许可证](https://github.com/Mrbt0907/The-Engender-Mod/blob/5972042a900176ce118993269e047df818faf03a/LICENSE) 保留所有权利，例外需创建者明确许可。另两分支根目录无 LICENSE，不能据此推定开放授权。委托方已确认获得授权，具体范围和许可条件待补充。原参考目录、实现代码和资源未收入本仓库。衍生源码分发及许可证选择须按具体授权核对，第三方组件另行核实。

执行依据为委托方提供的移植指南第 12 节，首次范围为 A0 和可独立进行的 A1。首轮只做静态核查。后续委托方允许源码编译，要求分批推送后继续编译。仍不打包模组或启动客户端和服务端。阶段 B 留待资源交付后处理。
