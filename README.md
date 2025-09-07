# Augment User Manage

一个用于管理和监控 Augment 用户信息的 IntelliJ IDEA 插件。

## 功能特性

### 🔧 核心功能

- **状态栏显示**：在 IDEA 右下角状态栏实时显示剩余次数
- **详细信息查看**：通过帮助菜单查看完整的账户信息
- Token 配置：在设置面板中配置 Portal Token 与自动刷新间隔
- 自动刷新：定期更新（默认每5分钟，可在设置中调整1-60分钟）
- 连接测试：验证 Token 的有效性

### 📊 显示信息

- 剩余次数
- 客户ID
- 账户状态（激活/未激活）
- 过期时间
- 最后更新时间

## 安装和配置

### 1. 安装插件

1. 打开 IntelliJ IDEA
2. 进入 `File → Settings → Plugins`
3. 点击 `Install Plugin from Disk...`
4. 选择编译生成的插件文件（`build/distributions/aug-cx-1.0-SNAPSHOT.zip`）
5. 重启 IDEA

### 2. 配置 Token

1. 打开设置：`File → Settings → Tools → Augment`
2. 在 "Portal Token" 字段中输入您的 Token
3. 可选：设置“自动刷新间隔”（1-60 分钟，默认 5 分钟）
4. 点击 "测试连接" 验证 Token
5. 点击 "Apply" 保存配置

### 3. 获取 Token

1. 登录到您的 Augment 账户
2. 访问账户管理页面
3. 找到 Portal 链接，格式类似：`https://portal.withorb.com/dashboard?token=your_token_here`
4. 复制 URL 中 token= 后面的值，粘贴到插件的 “Portal Token” 输入框

## 使用方法

### 状态栏显示

配置完成后，IDEA 右下角状态栏将显示：
- `Augment: 剩余: 1234` - 显示当前剩余次数
- `Augment: 加载中...` - 正在获取信息
- `Augment: 错误` - 获取信息失败
- `Augment: --` - 未配置或无数据

**交互功能：**
- 点击状态栏组件可手动刷新信息
- 鼠标悬停显示详细的工具提示信息

### 详细信息查看

通过 `Help → Augment Token 信息` 打开详细信息对话框，显示：

**基本信息**
- 客户ID
- 账户状态

**使用情况**
- 剩余次数
- 过期时间
- 最后更新时间

**配置信息**
- Token 配置状态
- 刷新间隔

### 设置管理

在 `File → Settings → Tools → Augment` 中可以：
- 修改 Token 与刷新间隔
- 测试连接有效性
- 查看配置状态

## 技术架构

### 主要组件

1. **AugmentTokenService** - Token管理服务
   - 负责 Token 与刷新间隔的存储和管理
   - 提供用户信息获取接口
   - 持久化配置到 `augment-token.xml`

2. **AugmentStatusBarWidget** - 状态栏组件
   - 显示剩余次数信息
   - 自动定期刷新（默认5分钟，可配置）
   - 支持手动刷新和工具提示

3. **AugmentConfigurable** - 配置面板
   - Token 输入和验证
   - 自动刷新间隔配置、连接测试功能
   - 配置状态显示

4. **AugmentInfoDialog** - 详细信息对话框
   - 完整的用户信息展示
   - 实时数据刷新
   - 快速访问设置

5. **PortalApiService** - API服务
   - 与 Portal API 通信
   - 获取客户信息和账本摘要
   - 错误处理和重试机制

### API 集成

插件通过以下 API 获取用户信息：

1. **Customer Info API**
   ```
   GET https://portal.withorb.com/api/v1/customer_from_link?token={token}
   ```

2. **Ledger Summary API**
   ```
   GET https://portal.withorb.com/api/v1/customers/{customer_id}/ledger_summary?pricing_unit_id={unit_id}&token={token}
   ```

### 数据流程

1. 用户配置 Token
2. 调用 Customer Info API 获取客户ID
3. 调用 Ledger Summary API 获取使用情况
4. 更新 UI 显示
5. 定期自动刷新

## 开发信息

### 项目结构

```
src/main/kotlin/com/wlxzz/augcx/
├── action/
│   └── ShowAugmentInfoAction.kt      # 帮助菜单动作
├── model/
│   └── TokenData.kt                  # 数据模型
├── service/
│   ├── AugmentTokenService.kt        # Token管理服务
│   └── PortalApiService.kt           # API服务
└── ui/
    ├── AugmentConfigurable.kt        # 配置面板
    ├── AugmentInfoDialog.kt          # 详细信息对话框
    ├── AugmentStatusBarWidget.kt     # 状态栏组件
    └── AugmentStatusBarWidgetFactory.kt # 状态栏工厂
```

### 依赖项

- Kotlin 2.1.0
- IntelliJ Platform 2025.1
- Gson 2.10.1
- Kotlinx Coroutines 1.7.3

### 构建要求

- Java 21 或更高版本
- Gradle 8.x
- IntelliJ IDEA 2025.1 或更高版本

## 故障排除

### 常见问题

**1. 状态栏不显示信息**
- 检查 Token 是否已配置
- 验证网络连接
- 查看 IDEA 日志中的错误信息

**2. 连接测试失败**
- 确认 Token 格式正确（长度≥10）
- 检查网络连接
- 验证网络防火墙设置

**3. 信息更新不及时**
- 手动点击状态栏组件刷新
- 检查自动刷新间隔设置
- 重启 IDEA 重新加载插件

### 日志查看

在 IDEA 中查看插件日志：
1. `Help → Show Log in Explorer`
2. 打开 `idea.log` 文件
3. 搜索 "AugmentTokenService" 或 "AugmentStatusBarWidget"

## 安全注意事项

- Portal URL 包含敏感的 token 信息，请妥善保管
- 配置信息存储在本地，不会上传到外部服务器
- 所有 API 调用使用 HTTPS 加密传输
- 建议定期更新 token 以确保安全性

## 版本历史

### 1.0.0 (当前版本)
- 初始版本发布
- 支持 Portal URL 配置
- 状态栏显示剩余次数
- 帮助菜单显示详细信息
- 自动刷新和手动刷新功能
- 连接测试和配置验证

## 许可证

本项目采用 MIT 许可证。详见 LICENSE 文件。

## 快速开始指南

### 第一次使用

1. **安装插件后重启 IDEA**
2. **配置 Token**：
   - 打开 `File → Settings → Tools → Augment`
   - 输入您的 Token；可设置自动刷新间隔（1-60 分钟）
   - 点击"测试连接"验证
   - 点击"Apply"保存
3. **查看状态**：
   - 右下角状态栏将显示剩余次数
   - 通过 `Help → Augment Token 信息` 查看详细信息

### 日常使用

- **监控使用情况**：状态栏实时显示剩余次数
- **手动刷新**：点击状态栏组件
- **查看详情**：使用帮助菜单或鼠标悬停工具提示
- **更新配置**：随时在设置中修改 Token 与刷新间隔

## 支持

如有问题或建议，请联系开发团队或提交 Issue。
