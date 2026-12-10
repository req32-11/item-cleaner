# 掉落物清理 ItemCleaner

Minecraft 1.21.1 / NeoForge 21.1.268 模组，版本号 `1.21.1-1.0.0`。

## 支持的版本（仅此一个）

| 项 | 范围 | 说明 |
|---|---|---|
| Minecraft | **仅 1.21.1** | `[1.21.1,1.21.2)`，1.21.2 及以上会直接拒绝加载 |
| NeoForge | 21.1.0 – 21.1.x | `[21.1.0,21.2.0)`，构建验证版本 21.1.268 |
| Java | 21 | 编译目标 `release = 21` |

版本范围写死在 `META-INF/neoforge.mods.toml` 的依赖声明里，不是靠文档约定。装到 1.20.x、1.21.2 或更新的版本上，NeoForge 会在启动时直接报缺依赖，不会进游戏再崩。

要给别的 MC 版本用，得另建一份工程改 `neoForge.version` 重新编译，同一个 jar 跨不过去：1.21.2 之后 Mojang 改过内部映射和部分 API，源码层面就不兼容。

## 功能

- 以玩家为中心，扫描一个边长为 `rangeBlocks` 的正方形区域（默认 128 格，竖直 ±64 格）。
- 区域里一旦有掉落物，立刻开始倒计时（默认 10 秒），屏幕下方中间显示：
  `掉落物清理：N 秒后清理（M 个）`，剩 3 秒变红并闪烁。
- 倒计时期间如果掉落物被捡光，倒计时自动取消。
- 到点后服务端删除区域内所有掉落物，并在聊天栏提示 `已清理 N 个掉落物`。
- 按 `J` 打开设置界面：开关清理功能、调范围（16–512 格）、调倒计时（3–60 秒），改完立即生效并写入 `config/itemcleaner.json`。

## 实现要点

- 计数逻辑在 `ItemCleanupTracker`，服务端和客户端各持一个实例：服务端负责真删，客户端只负责算剩余秒数给 HUD 用。同一套判定规则，单人游戏里两边完全一致。
- 不依赖网络包，所以单人/联机都能用，联机时客户端显示的秒数以自己看到的掉落物为准。
- 配置用自写的 Gson JSON 而不是 `ModConfig`，因为设置界面要即时改即时生效。

## 构建

```
set JAVA_HOME=C:\Users\req32\.jdks\jdk-21
set GRADLE_USER_HOME=D:\gradle-home
gradlew.bat build
```

产物在 `build\libs\itemcleaner-1.21.1-1.0.0.jar`。

### 网络说明（重要）

官方 maven `maven.neoforged.net` 在这台机器上整条线路不通（TCP 443 超时，DoH 拿到的 IP 也不通），
所以本工程做了两处绕行，换电脑或换网络后请复核：

1. `build.gradle` 里把 ModDevGradle 自己加的 `maven.neoforged.net` 仓库地址统一改写成
   `https://neoforged.forgecdn.net/releases`（forgecdn 镜像，neoforge / neoform / 各种工具都在）。
2. forgecdn 唯独缺 `net.neoforged:minecraft-dependencies:1.21.1` 这个 POM，于是用 Mojang 官方
   1.21.1 版本清单现场生成了一份放在 `local-maven/`，并在 `repositories` 里注册成本地仓库。
   生成规则：跳过带分类器的原生库、跳过 `natives` 条目、按 OS 规则过滤掉非 Windows 的库。

注意：`local-maven` 里那份 POM 是推导出来的，不是官方原件。如果哪天能直连官方 maven，
删掉 `local-maven` 和 `build.gradle` 里那段 URL 改写即可，行为只会更准。