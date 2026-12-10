package com.example.myapplication.agent

/**
 * 权限规则里的 `ALLOW` 能否替一个工具签字（纯函数，JVM 可单测）。
 *
 * 顺序是安全契约：**特权工具（`requiresApprovalAlways`：run_shell / 自写工具 / define_tool /
 * remember_fact / MCP 远端工具）永远不许被规则直接放行**。否则控制台里给 `run_shell` 点一次
 * "允许"，任意命令就会无审批、无日志地执行。
 *
 * 注意这里只影响"规则 vs 强制审批"这一对：shell 命令自身的记住清单闸门
 * （`ShellPolicy.gate`，含"记住此命令"）仍排在它后面，不受影响。
 */
internal fun allowRuleBeatsApproval(
    toolRule: ToolPermissionRule,
    privilegedApproval: Boolean,
): Boolean = toolRule == ToolPermissionRule.ALLOW && !privilegedApproval
