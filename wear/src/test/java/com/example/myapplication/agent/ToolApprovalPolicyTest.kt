package com.example.myapplication.agent

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * P0 守卫：权限规则里的 ALLOW **不许**替特权工具签字。
 *
 * 现状（0.0.0.320）控制台可自由输入工具名并选"允许"，而 `AgentDispatcher` 的
 * `toolRule == ALLOW -> AUTO_ALLOW` 分支排在 `forcedApproval` 之前 —— 于是
 * `run_shell` + 允许规则 = 无审批执行任意命令（连 `rm -rf /data` 也直接跑）。
 */
class ToolApprovalPolicyTest {

    @Test
    fun allowRuleNeverSignsForPrivilegedTools() {
        assertFalse(
            "特权工具 + ALLOW 规则必须仍然进审批页",
            allowRuleBeatsApproval(ToolPermissionRule.ALLOW, privilegedApproval = true),
        )
    }

    @Test
    fun allowRuleStillWorksForOrdinaryTools() {
        assertTrue(allowRuleBeatsApproval(ToolPermissionRule.ALLOW, privilegedApproval = false))
    }

    @Test
    fun nonAllowRulesAreUnaffectedByPrivilege() {
        assertFalse(allowRuleBeatsApproval(ToolPermissionRule.ASK, privilegedApproval = false))
        assertFalse(allowRuleBeatsApproval(ToolPermissionRule.ASK, privilegedApproval = true))
        assertFalse(allowRuleBeatsApproval(ToolPermissionRule.DENY, privilegedApproval = false))
        assertFalse(allowRuleBeatsApproval(ToolPermissionRule.DENY, privilegedApproval = true))
    }
}
