package com.wlxzz.augcx.service

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.intellij.openapi.diagnostic.Logger
import com.wlxzz.augcx.model.*
import java.io.IOException
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import java.time.LocalDateTime

/**
 * Portal API服务类
 * 负责与Portal API进行通信，获取用户信息和账本摘要
 */
class PortalApiService {
    
    companion object {
        private val LOG = Logger.getInstance(PortalApiService::class.java)
        private const val CUSTOMER_INFO_URL = "https://portal.withorb.com/api/v1/customer_from_link"
        private const val LEDGER_SUMMARY_URL = "https://portal.withorb.com/api/v1/customers/%s/ledger_summary"
        private const val USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36"
        private const val TIMEOUT_SECONDS = 30L
    }
    
    private val httpClient: HttpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(TIMEOUT_SECONDS))
        .build()
    
    private val gson: Gson = GsonBuilder()
        .setDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'")
        .create()
    
    /**
     * 从Portal URL中提取token
     */
    fun extractTokenFromPortalUrl(portalUrl: String?): String? {
        if (portalUrl.isNullOrBlank()) return null
        
        return try {
            val uri = URI.create(portalUrl)
            val query = uri.query ?: return null
            
            query.split("&")
                .map { it.split("=") }
                .find { it.size == 2 && it[0] == "token" }
                ?.get(1)
        } catch (e: Exception) {
            LOG.warn("Failed to extract token from portal URL: $portalUrl", e)
            null
        }
    }
    
    /**
     * 获取客户基本信息
     */
    suspend fun getCustomerInfo(token: String): Result<CustomerResponse> {
        return try {
            val url = "$CUSTOMER_INFO_URL?token=$token"
            val request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json, text/plain, */*")
                .header("Accept-Language", "en-US,en;q=0.9")
                .header("Accept-Charset", "utf-8")
                .timeout(Duration.ofSeconds(TIMEOUT_SECONDS))
                .GET()
                .build()
            
            val response = httpClient.send(request, HttpResponse.BodyHandlers.ofString())
            
            if (response.statusCode() == 200) {
                val customerResponse = gson.fromJson(response.body(), CustomerResponse::class.java)
                Result.success(customerResponse)
            } else {
                Result.failure(IOException("API request failed with status ${response.statusCode()}"))
            }
        } catch (e: Exception) {
            LOG.warn("Failed to get customer info", e)
            Result.failure(e)
        }
    }
    
    /**
     * 获取账本摘要信息
     */
    suspend fun getLedgerSummary(customerId: String, pricingUnitId: String, token: String): Result<LedgerSummaryResponse> {
        return try {
            val url = String.format(LEDGER_SUMMARY_URL, customerId) + "?pricing_unit_id=$pricingUnitId&token=$token"
            val request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json, text/plain, */*")
                .timeout(Duration.ofSeconds(TIMEOUT_SECONDS))
                .GET()
                .build()
            
            val response = httpClient.send(request, HttpResponse.BodyHandlers.ofString())
            
            if (response.statusCode() == 200) {
                val ledgerResponse = gson.fromJson(response.body(), LedgerSummaryResponse::class.java)
                Result.success(ledgerResponse)
            } else {
                Result.failure(IOException("API request failed with status ${response.statusCode()}"))
            }
        } catch (e: Exception) {
            LOG.warn("Failed to get ledger summary", e)
            Result.failure(e)
        }
    }
    
    /**
     * 通过token直接获取用户信息
     */
    suspend fun getUserInfoByToken(token: String): Result<UserInfo> {
        return try {
            // 1. 获取客户信息
            val customerResult = getCustomerInfo(token)
            if (customerResult.isFailure) {
                return Result.failure(customerResult.exceptionOrNull()!!)
            }

            val customer = customerResult.getOrNull()!!.customer
            if (customer.ledgerPricingUnits.isEmpty()) {
                return Result.failure(IllegalStateException("No pricing units found for customer"))
            }

            val customerId = customer.id
            val pricingUnitId = customer.ledgerPricingUnits[0].id

            // 2. 获取账本摘要
            val ledgerResult = getLedgerSummary(customerId, pricingUnitId, token)
            if (ledgerResult.isFailure) {
                return Result.failure(ledgerResult.exceptionOrNull()!!)
            }

            val ledgerSummary = ledgerResult.getOrNull()!!

            // 3. 构建用户信息
            val userInfo = UserInfo(
                customerId = customerId,
                creditsBalance = ledgerSummary.creditsBalance,
                expiryDate = ledgerSummary.creditBlocks?.firstOrNull()?.expiryDate,
                isActive = ledgerSummary.creditBlocks?.firstOrNull()?.isActive ?: false,
                email = customer.email,
                lastUpdated = LocalDateTime.now()
            )

            Result.success(userInfo)
        } catch (e: Exception) {
            LOG.warn("Failed to get user info by token", e)
            Result.failure(e)
        }
    }

    /**
     * 获取完整的用户信息（通过Portal URL）
     * 组合调用客户信息和账本摘要API
     */
    suspend fun getUserInfo(portalUrl: String): Result<UserInfo> {
        return try {
            // 1. 提取token
            val token = extractTokenFromPortalUrl(portalUrl)
                ?: return Result.failure(IllegalArgumentException("Invalid portal URL: cannot extract token"))

            // 2. 使用token获取用户信息
            getUserInfoByToken(token)
        } catch (e: Exception) {
            LOG.warn("Failed to get user info from portal URL", e)
            Result.failure(e)
        }
    }
}
