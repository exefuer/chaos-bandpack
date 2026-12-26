# Chaos 制作台 · 9 Pro

基于 WenHuaYiYang/chaos-bandpack 的 Android 移植版，保留原版 Compose 界面、字体子集化、字集选项、度量归一化、图片处理、预览和本地导出。原版代码的 AGPL-3.0 与第三方许可继续适用。

投递包适配 **小米手环 9 Pro，N67，中国版固件 3.1.190**（导入模板固定在本仓库 `app/src/main/pack/nine_importer.lua.in`）。内置的安装表盘仍是 v2.1（固件 3.1.187），只供 3.1.187 系统使用；3.1.190 请使用 Chaos 2.2-alpha.81 / Chaos 52 安装器。不使用 10 Pro 的 `chaos_sup.ko`，不修改或刷写固件。

## 使用

1. 手机上安装 APK。首页点击“导出手环 Chaos 安装表盘”，保存 `Chaos-9Pro-3.1.187-v2.1.bin`（这是 v2.1 配套安装表盘，只供 3.1.187；固件 3.1.190 请用 Chaos 2.2-alpha.81 安装器，本 App 不内置）。
2. 用支持 9 Pro 的表盘侧载工具把安装表盘传到手环；选择表盘，点击“安装应用”。之后可以换回常用表盘。
3. 手机制作字体或图标包并导出 `.bin`，同样用表盘侧载工具传到手环。字体页与图标页均可修改**表盘封面**：默认按标题自动生成，也可选择本地图片（居中裁切为 336×480，圆角外透明）作为手环表盘列表封面；“恢复默认”可切回自动封面。投递包内置 3.1.190 导入模板，导入时会读取 `/system/version/version.ini` 并校验系统版本是否为 3.1.190。
4. 选择新传入的素材表盘，点击“导入素材”。成功后打开原生 Chaos → 系统美化 → 字体/图标，选择这套素材启用。

制作台本身不连接手环，也不内置蓝牙传输、官方签名或自动安装服务；与上游一样，负责生成可侧载的表盘资源包。手机支持 Android 8.0 及以上。

## 目前范围

- 字体：TrueType 轮廓的独立 TTF/OTF 文件。CFF、TTC、WOFF 不支持；制作流程会检查必需字集，提供简体/繁体档与度量归一化。
- 图标：83 个槽位：29 桌面、12 控制中心、14 设置、28 天气/心率/血氧资源。按英文 stem 或分类中文名匹配；重名须加前缀，例如“桌面_运动”“设置_运动”。
- 原生 Chaos：RAM 安装；安装器提供默认关闭的自动重装开关，仅当重启时保持安装器表盘为当前表盘才能触发。其他表盘下重启仍需切回安装器；素材文件保存在 `/data/chaos`，不用重新导入。
- 字体、图标各有 8 个槽位。导入器只使用空槽位，不覆盖已有文件或索引。字体使用后受到原生缓存保护，不能本次开机内直接覆写；需要升级素材时用新短名和空槽位。
- APK 不附带用户字体、系统原图标或固件镜像。预览缺少系统原图时显示占位；未选择的图标保持系统原样。

## N67 格式

资源壳魔数 `0x1234A55A`，Lua 条目数/记录表指针位于 `0xD8/0xDC`，Lua 路径统一 `_lua/_Lua/`。每个文件叶头使用 `<HBB16x>`：16 位数据长度、零保留字节、8 位 ASCII 路径长度。手机端将字体拆成不超过 64000 字节的分块；最多 8 MB，避免单文件跨越 N67 的长度边界。

图标为 BGRA8888，4 字节小端头 `5 | (width << 10) | (height << 21)`；桌面 100×100，其他资源按原尺寸 48×48、64×64 或 64×56 导出，每张 `4 + width * height * 4` 字节。缩放保留上游 Lanczos-3 与预乘 alpha 处理，避免透明边缘黑线。

导入 Lua 流式读取 4096 字节，在独立的每文件长度与字节和检查通过后提交。字体先写 `.pending`，索引最后通过 `os.rename` 提交。失败会清理本次新文件并保留旧索引；提交前再次检查索引有没有被其他程序修改。导入日志 `/data/chaos-import.log`。

## 构建

安装 JDK 21、Android SDK Platform 37.0、Build Tools 37.0.0。将配套的 `chaos-9pro` 放在本目录旁（默认 `../chaos-9pro`），或设置 `-Pchaos.repo=绝对路径`。设备仓库需要含 `n67/generated/resource.bin`（安装表盘）与 `n67/assets/icon.bin`（应用图标）；`n67/icon-mapping.json`、`n67/system-icon-mapping.json` 只给单元测试用。投递包用的导入模板已固定在本仓库 `app/src/main/pack/nine_importer.lua.in`（3.1.190，SHA-256 `572f547c149dba5263afff65d57a9d4f877ae7014cef3fe49bb333ac8d721fad`），release 构建会核对哈希，不再从设备仓库读取 `n67/importer.lua.in`。

```
python tools/generate_n67_golden.py --chaos-repo ../chaos-9pro
gradlew.bat assembleRelease "-Pchaos.repo=../chaos-9pro" "-Pchaos.stockIcons=false"
```

发布签名配置由本机 `keystore.properties` 提供，格式见上游 README；密钥不随源码包分发。未提供签名配置的 release 需要自行签名。APK 素材校验同时支持已签名和未签名产物。

N67 测试与原版 P67 测试分离：`upstream-tests-p67/` 保存被替换的旧设备测试，N67 的 JVM 测试覆盖容器与独立 Python 参考逐字节比对、图标映射、通道、完整性、字体分块和投递 Lua。字体完整测试需通过 `-Pchaos.font.src=独立TTF路径` 指定本地覆盖 GB2312 的测试字体；缺少此文件的上游字体用例会跳过，不能据此宣称字体处理验证通过。

```
gradlew.bat testDebugUnitTest "-Pchaos.font.src=独立TTF路径"
node tools/test_n67_importer.cjs
```

第二条使用第一条实际产出的投递 Lua，模拟文件系统与 LVGL，验证流式写入、旧素材保护、失败回滚及索引并发。软件构建与模拟测试不等于真机验证，首次导入需要在手环上确认。

上游：<https://github.com/WenHuaYiYang/chaos-bandpack>；设备侧上游：<https://github.com/WenHuaYiYang/Chaos-Module>。

## 3.1.190 投递包适配说明

- 3.1.190 对应 `Sodaol/Chaos-Module-9p` 的 `n67-port` 分支（`ports/n67`，Chaos 52 / 2.2-alpha.81 构建线）。其 `icon-mapping.json` 与 `system-icon-mapping.json` 的内容与 v2.1（3.1.187）一致，仍是 83 个槽位、尺寸不变，因此图标制作与打包逻辑无需改动。
- 投递包只替换了导入模板：`app/src/main/pack/nine_importer.lua.in`（9,513 字节，SHA-256 `572f547c…1fad`）取自上线的 `ports/n67/n67/importer.lua.in`（统一 LF）。它读取 `/system/version/version.ini` 并只接受 `version = 3.1.190`，其余行为与 v2.1 相同：流式校验长度/字节和、只写 `/data/chaos/font` 或 `/data/chaos/icons` 的空槽、失败回滚并保留旧索引。
- 安装表盘没有更换：本构建内置的 `chaos-installer.bin` 仍是 v2.1 的 `n67/generated/resource.bin`（139,998 字节，SHA-256 `fc6abe21…`，3.1.187），不能用于 3.1.190。3.1.190 请使用 Chaos 2.2-alpha.81 安装器（官网标称 SHA-256 `d3f948ea…`，本 App 不内置）。
- 3.1.190 投递包尚未在真机 3.1.190 手环上验证导入；首次使用请在表盘侧载后确认。

## v2.1 原生功能与使用限制

Chaos 首页新增整合后的文件管理与终端入口：文件编辑、连续滚动、光标定位、文件操作、交互式 NSH 和脚本执行沿用此前文件管理器 v6。原生端新增 54 个准确 N67 资源路径，缺少素材保留原图；不会用 P67 的 LVGL9 地址修改 N67。

手机端仍是素材生成器，需要侧载工具传输。安装器自动重装需要重启时保持此表盘，不能在任意表盘后自启动。原生资源缓存本次开机上限 2 MiB，超过时保留原图；未提供全体系统资源覆盖。构建与模拟测试已完成，实机显示/交互、终端和重启行为尚待手环验证。
