# 校园咖啡 · 定制与下单

软件工程作业4。Java 21 / Spring Boot 3.5、Vue 3 / TypeScript、MySQL 8.4。移动端 H5，完整实现定制、建单、付款码支付接入、制作、取杯及异常处理。源文件保留在当前目录，未修改作业3文档。

GitHub 仓库：[zhongyanyang/campus-coffee-ordering-hw4](https://github.com/zhongyanyang/campus-coffee-ordering-hw4)

## 本机启动

需要 JDK 21、Node.js 22.12+、Docker Desktop。项目脚本自动下载并校验 Maven；首次启动需要联网下载依赖。

在项目根目录打开两个 PowerShell 窗口：

    # 窗口1：启动 MySQL、构建并运行后端
    powershell -ExecutionPolicy Bypass -File .\scripts\Start-Backend.ps1

    # 窗口2：安装前端依赖并启动
    powershell -ExecutionPolicy Bypass -File .\scripts\Start-Frontend.ps1

访问 http://127.0.0.1:5184 ，浏览器 F12 切换手机模式（推荐390×844）。后端为 http://127.0.0.1:8084 ，健康检查 /api/health。端口独立于其他常见开发项目，前端占用时直接报错，避免误访问其他项目。

关闭运行窗口或按 Ctrl+C 停止应用。docker compose stop mysql 停止本项目数据库，数据保留在命名卷中。不要删除卷，否则会丢失订单。

已有 MySQL 时可使用 database/create-database.sql，通过 DB_URL、DB_USER、DB_PASSWORD 配置连接，直接运行打包后的 Java 程序。表结构与饮品初始化位于 backend/src/main/resources/schema.sql、data.sql；重复启动不覆盖现有数据。

## 支付配置

默认使用本地演示支付，可无凭据点通下单、支付、制作和取杯流程。演示付款只生成本地演示流水，不访问微信、不扣款；页面会明确标注“本地演示支付”。官方微信V2仿真适配器仍可启用，但当前没有商户凭据，因此实际平台联调尚未执行。

复制配置模板：

    Copy-Item backend/config/application.local.example.yml backend/config/application.local.yml

取得官方仿真凭据后，将 mode 改为 `WECHAT_SANDBOX`，填写 app-id、merchant-id、api-v2-key 和 PKCS12 商户 API 证书的绝对路径；证书密码通常为商户号，以实际配置为准。若已有官方 sandbox_signkey，可填写 sandbox-key，无需再调用获取接口。配置文件与证书均已加入忽略规则，勿交作业或提交到版本库。

也支持环境变量 WECHAT_PAYMENT_MODE、WECHAT_APP_ID、WECHAT_MCH_ID、WECHAT_API_V2_KEY、WECHAT_SANDBOX_KEY、WECHAT_CERT_PATH、WECHAT_CERT_PASSWORD。`WECHAT_PAYMENT_MODE=DEMO` 为默认本地演示模式；`WECHAT_PAYMENT_MODE=WECHAT_SANDBOX` 使用官方仿真接口，请求金额默认为1分，业务订单保持原价。具体说明见 docs/实现与支付说明.md。本地配置变更后重启后端。

## 演示步骤

1. 打开菜单，红茶拿铁售罄不可选择。选择拿铁、大杯、燕麦奶，合计为21元。
2. 点击去支付，订单保存至 MySQL；刷新页面，规格、价格和倒计时保持。
3. 默认演示模式下，在付款页输入任意18位数字，即可模拟支付成功并进入制作；全程不产生真实扣款。
4. 取得凭据并切换至官方模式后，输入官方测试要求的付款码，支付请求与主动查单确认成功后自动制作；默认每杯30秒。
5. 制作完成显示 A3 取杯口，8秒后自动返回首页。制作途中刷新或重启后端，会根据持久化任务恢复进度。

设备模式可配置为 NORMAL、FAIL_ONCE、REJECT。后两者分别用于首次派单失败后重试成功、两次失败后发起撤销补偿。COFFEE_DURATION_SECONDS 可缩短演示时长。成功支付状态只接受支付适配器确认；设备模拟是作业允许的桩模块。

## 验证

    # 后端自动化测试，不要求 Docker 或支付凭据（独立 H2 测试库）
    $maven = & .\scripts\Get-Maven.ps1
    & $maven -q -f backend/pom.xml test

    # 前端类型检查与生产构建
    cd frontend
    npm.cmd ci
    npm.cmd run build

    # 浏览器测试：先启动两个服务
    npx.cmd playwright install chromium
    npm.cmd run test:e2e

后端测试覆盖本地演示适配器，并在测试上下文中替换外部网关验证状态机及补偿。浏览器的进度和取杯页面测试使用明确标注的 HTTP fixture；这些fixture不作为微信官方接口联调证据。实际结果详见 docs/验证记录.md。
