package com.wlxzz.augcx.model

import com.google.gson.annotations.SerializedName
import java.time.LocalDateTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

/**
 * Token数据模型
 * 对应文档中的TokenData结构
 */
data class TokenData(
    val id: String,
    @SerializedName("tenant_url")
    val tenantUrl: String,
    @SerializedName("access_token")
    val accessToken: String,
    @SerializedName("created_at")
    val createdAt: LocalDateTime,
    @SerializedName("updated_at")
    val updatedAt: LocalDateTime,
    @SerializedName("portal_url")
    val portalUrl: String? = null,
    @SerializedName("email_note")
    val emailNote: String? = null,
    @SerializedName("ban_status")
    val banStatus: Any? = null,
    @SerializedName("portal_info")
    val portalInfo: PortalInfo? = null
)

/**
 * Portal信息结构
 * 包含剩余额度、过期时间和账户状态
 */
data class PortalInfo(
    @SerializedName("credits_balance")
    val creditsBalance: Int,
    @SerializedName("expiry_date")
    val expiryDate: String? = null,
    @SerializedName("is_active")
    val isActive: Boolean = false
)

/**
 * 客户信息API响应
 */
data class CustomerResponse(
    val customer: Customer
)

data class Customer(
    val id: String,
    @SerializedName("ledger_pricing_units")
    val ledgerPricingUnits: List<PricingUnit>,
    val email: String? = null
)

data class PricingUnit(
    val id: String
)

/**
 * 账本摘要API响应
 */
data class LedgerSummaryResponse(
    @SerializedName("credits_balance")
    val creditsBalance: Int,
    @SerializedName("credit_blocks")
    val creditBlocks: List<CreditBlock>? = null
)

data class CreditBlock(
    @SerializedName("expiry_date")
    val expiryDate: String,
    @SerializedName("is_active")
    val isActive: Boolean
)

/**
 * 用户信息汇总
 * 用于在UI中展示
 */
data class UserInfo(
    val customerId: String,
    val creditsBalance: Int,
    val expiryDate: String? = null,
    val isActive: Boolean = false,
    val email: String? = null,
    val lastUpdated: LocalDateTime = LocalDateTime.now()
) {
    /**
     * 格式化显示剩余次数
     */
    fun getFormattedBalance(): String {
        return "剩余: $creditsBalance"
    }
    
    /**
     * 格式化显示过期时间
     */
    fun getFormattedExpiryDate(): String {
        return if (expiryDate != null) {
            try {
                // 尝试解析ISO 8601格式的日期时间
                val zonedDateTime = ZonedDateTime.parse(expiryDate)
                val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
                zonedDateTime.format(formatter)
            } catch (e: DateTimeParseException) {
                try {
                    // 如果失败，尝试解析不带时区的格式
                    val localDateTime = LocalDateTime.parse(expiryDate.replace("Z", ""))
                    val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
                    localDateTime.format(formatter)
                } catch (e2: DateTimeParseException) {
                    // 如果都失败，显示原始字符串
                    expiryDate
                }
            }
        } else {
            "无过期时间"
        }
    }
    
    /**
     * 获取状态描述
     */
    fun getStatusDescription(): String {
        return if (isActive) "激活" else "未激活"
    }
}
