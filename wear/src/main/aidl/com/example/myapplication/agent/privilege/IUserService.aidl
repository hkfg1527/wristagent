package com.example.myapplication.agent.privilege;

interface IUserService {
    /** 老协议：时限由服务端自己按出厂值决定。 */
    String runCommand(String command);

    /** 新协议：时限由调用方（工具层）给定，一路传到服务端真正 exec 的那一行。 */
    String runCommandWithTimeout(String command, long timeoutMs);

    void destroy();
}
