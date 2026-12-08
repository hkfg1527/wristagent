package com.example.myapplication.agent

import android.content.ContextWrapper
import com.example.myapplication.agent.contract.SecurityMode
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ToolPermissionRuleTest {

    private fun toolDef(name: String) = ToolDefinition(
        name = name,
        description = "测试工具 $name",
        parametersSchema = JSONObject()
    )

    @Test
    fun perToolAllowRule_overridesRiskyPolicyForBuiltinAndMcpTools() {
        val prefs = AgentPreferences(FakeSharedPreferences()).apply {
            toolApprovalPolicy = ToolApprovalPolicy.RISKY
            toolRulesJson = """{"run_shell":"allow","mcp_github_search":"allow"}"""
        }
        val registry = AgentToolRegistry(ContextWrapper(null), prefs)

        assertEquals(
            "单工具 ALLOW 必须覆写 RISKY，run_shell 无需再次确认",
            ToolPermissionRule.ALLOW,
            registry.resolveToolApproval("run_shell")
        )
        assertEquals(
            "单工具 ALLOW 必须覆写 mcp_* 默认强制审批",
            ToolPermissionRule.ALLOW,
            registry.resolveToolApproval("mcp_github_search")
        )
        assertEquals(
            "未配置覆写规则的强制审批工具仍需确认",
            ToolPermissionRule.ASK,
            registry.resolveToolApproval("define_tool")
        )
    }

    @Test
    fun perToolDenyRule_blocksExecutionEvenInPermissiveMode() {
        val prefs = AgentPreferences(FakeSharedPreferences()).apply {
            securityMode = SecurityMode.EXPERT
            toolApprovalPolicy = ToolApprovalPolicy.NEVER
            toolRulesJson = """{"run_shell":"deny","mcp_github_delete":"deny"}"""
        }
        val registry = AgentToolRegistry(ContextWrapper(null), prefs)

        assertEquals(
            "即使在 NEVER + EXPERT 下，DENY 规则也必须硬拦截",
            ToolPermissionRule.DENY,
            registry.resolveToolApproval("run_shell")
        )
        assertEquals(
            "即使在 NEVER + EXPERT 下，mcp_* 的 DENY 规则也必须硬拦截",
            ToolPermissionRule.DENY,
            registry.resolveToolApproval("mcp_github_delete")
        )
        assertEquals(
            "未命中 DENY 的普通工具在 NEVER 下允许放行",
            ToolPermissionRule.ALLOW,
            registry.resolveToolApproval("get_device_status")
        )
    }

    @Test
    fun disabledMcpToolAndUnsupportedToolCall_filterActiveDefinitions() {
        val prefs = AgentPreferences(FakeSharedPreferences()).apply {
            mcpDisabledToolsJson = """["mcp_github_search"]"""
        }
        val registry = AgentToolRegistry(ContextWrapper(null), prefs)
        val base = listOf(
            toolDef("get_device_status"),
            toolDef("mcp_github_search"),
            toolDef("mcp_weather"),
            toolDef("run_shell")
        )

        val filtered = registry.activeDefinitions(
            supportsToolCall = true,
            baseDefinitions = base
        )
        assertEquals(
            "被禁用的 MCP 工具不得出现在 activeDefinitions 中",
            listOf("get_device_status", "mcp_weather", "run_shell"),
            filtered.map { it.name }
        )

        val disabledAll = registry.activeDefinitions(
            supportsToolCall = false,
            baseDefinitions = base
        )
        assertTrue(
            "模型不支持 tool_call 时必须返回 0 个工具（含特权工具）",
            disabledAll.isEmpty()
        )
        assertTrue(
            "默认调用 getToolDefinitions() 时 supportsToolCall=false 也必须返回 0 个工具",
            registry.activeDefinitions(supportsToolCall = false).isEmpty()
        )
    }
}
