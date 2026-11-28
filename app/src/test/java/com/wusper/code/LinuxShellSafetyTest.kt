package com.wusper.code

import com.wusper.code.core.shell.ShellSafetyClassifier
import com.wusper.code.data.model.PermissionLevel
import org.junit.Assert.*
import org.junit.Test

class LinuxShellSafetyTest {

    private val ws = "/data/user/0/com.wusper.code/files/workspace"
    private val whitelist = "ls,pwd,cat,grep,find,git status"

    @Test
    fun detectsWorkspaceEscape() {
        assertTrue(ShellSafetyClassifier.attemptsWorkspaceEscape("cat ../secret.txt", ws))
        assertTrue(ShellSafetyClassifier.attemptsWorkspaceEscape("ls /sdcard/Download", ws))
        assertFalse(ShellSafetyClassifier.attemptsWorkspaceEscape("ls -la src/", ws))
        assertFalse(ShellSafetyClassifier.attemptsWorkspaceEscape("cat $ws/README.md", ws))
    }

    @Test
    fun enforcesPermissionLevels() {
        assertTrue(ShellSafetyClassifier.requiresUserApproval("ls", PermissionLevel.ALWAYS_REVIEW, whitelist, ws))
        assertFalse(ShellSafetyClassifier.requiresUserApproval("ls -la", PermissionLevel.AUTO_REVIEW, whitelist, ws))
        assertTrue(ShellSafetyClassifier.requiresUserApproval("rm -rf build", PermissionLevel.AUTO_REVIEW, whitelist, ws))
        assertFalse(ShellSafetyClassifier.requiresUserApproval("rm -rf build", PermissionLevel.WORKSPACE_FULL, whitelist, ws))
        assertTrue(ShellSafetyClassifier.requiresUserApproval("ls /sdcard", PermissionLevel.WORKSPACE_FULL, whitelist, ws))
        assertFalse(ShellSafetyClassifier.requiresUserApproval("ls /sdcard", PermissionLevel.FULL_ACCESS, whitelist, ws))
    }
}
