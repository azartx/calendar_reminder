package com.solo4.calendarreminder.calendar.utils

import java.io.File
import java.util.Locale

private const val WINDOWS_RUN_KEY = "HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Run"
private const val AUTOSTART_VALUE_NAME = "CalendarReminder"
private const val AUTOSTART_LABEL = "com.solo4.calendarreminder"

private enum class DesktopOs {
    Windows,
    Mac,
    Linux,
    Unknown,
}

actual fun isAutostartSupported(): Boolean = currentOs() != DesktopOs.Unknown

actual fun isAutostartEnabled(): Boolean {
    return runCatching {
        when (currentOs()) {
            DesktopOs.Windows -> isWindowsAutostartEnabled()
            DesktopOs.Mac -> launchAgentFile().exists()
            DesktopOs.Linux -> linuxDesktopFile().exists()
            DesktopOs.Unknown -> false
        }
    }.getOrDefault(false)
}

actual fun setAutostartEnabled(enabled: Boolean): Boolean {
    return runCatching {
        when (currentOs()) {
            DesktopOs.Windows -> if (enabled) enableWindowsAutostart() else disableWindowsAutostart()
            DesktopOs.Mac -> if (enabled) enableMacAutostart() else disableMacAutostart()
            DesktopOs.Linux -> if (enabled) enableLinuxAutostart() else disableLinuxAutostart()
            DesktopOs.Unknown -> false
        }
    }.getOrDefault(false)
}

private fun currentOs(): DesktopOs {
    val osName = System.getProperty("os.name").orEmpty().lowercase(Locale.ROOT)
    return when {
        osName.contains("win") -> DesktopOs.Windows
        osName.contains("mac") || osName.contains("darwin") -> DesktopOs.Mac
        osName.contains("linux") -> DesktopOs.Linux
        else -> DesktopOs.Unknown
    }
}

private fun currentLaunchParts(): List<String>? {
    val info = ProcessHandle.current().info()
    val executable = info.command().orElse(null) ?: return null
    val arguments = info.arguments().orElse(emptyArray()).toList()
    val executableName = File(executable).name.lowercase(Locale.ROOT)
    return if (executableName == "java" || executableName == "java.exe") {
        val classpath = System.getProperty("java.class.path").orEmpty()
        val mainClass = System.getProperty("sun.java.command").orEmpty().substringBefore(' ')
        if (classpath.isBlank() || mainClass.isBlank()) return null
        listOf(executable, "-cp", classpath, mainClass)
    } else {
        listOf(executable) + arguments
    }
}

private fun quoteForShell(argument: String): String {
    return if (argument.any { it.isWhitespace() || it == '"' }) {
        "\"${argument.replace("\"", "\\\"")}\""
    } else {
        argument
    }
}

private fun currentLaunchCommand(): String? {
    return currentLaunchParts()?.joinToString(" ") { quoteForShell(it) }
}

private fun isWindowsAutostartEnabled(): Boolean {
    val process = ProcessBuilder("reg", "query", WINDOWS_RUN_KEY, "/v", AUTOSTART_VALUE_NAME)
        .redirectErrorStream(true)
        .start()
    val output = process.inputStream.bufferedReader().use { it.readText() }
    return process.waitFor() == 0 && output.contains(AUTOSTART_VALUE_NAME)
}

private fun enableWindowsAutostart(): Boolean {
    val command = currentLaunchCommand() ?: return false
    val process = ProcessBuilder(
        "reg", "add", WINDOWS_RUN_KEY,
        "/v", AUTOSTART_VALUE_NAME,
        "/t", "REG_SZ",
        "/d", command,
        "/f",
    ).redirectErrorStream(true).start()
    process.inputStream.bufferedReader().use { it.readText() }
    return process.waitFor() == 0
}

private fun disableWindowsAutostart(): Boolean {
    val process = ProcessBuilder("reg", "delete", WINDOWS_RUN_KEY, "/v", AUTOSTART_VALUE_NAME, "/f")
        .redirectErrorStream(true)
        .start()
    process.inputStream.bufferedReader().use { it.readText() }
    process.waitFor()
    return true
}

private fun launchAgentFile(): File {
    return File(System.getProperty("user.home"), "Library/LaunchAgents/$AUTOSTART_LABEL.plist")
}

private fun enableMacAutostart(): Boolean {
    val parts = currentLaunchParts() ?: return false
    val file = launchAgentFile()
    file.parentFile?.mkdirs()
    val argumentsXml = parts.joinToString("\n") { "        <string>${escapeXml(it)}</string>" }
    file.writeText(
        """
        <?xml version="1.0" encoding="UTF-8"?>
        <!DOCTYPE plist PUBLIC "-//Apple//DTD PLIST 1.0//EN" "http://www.apple.com/DTDs/PropertyList-1.0.dtd">
        <plist version="1.0">
        <dict>
            <key>Label</key>
            <string>$AUTOSTART_LABEL</string>
            <key>ProgramArguments</key>
            <array>
        $argumentsXml
            </array>
            <key>RunAtLoad</key>
            <true/>
        </dict>
        </plist>
        """.trimIndent() + "\n"
    )
    return true
}

private fun disableMacAutostart(): Boolean {
    val file = launchAgentFile()
    return !file.exists() || file.delete()
}

private fun linuxDesktopFile(): File {
    return File(System.getProperty("user.home"), ".config/autostart/calendar-reminder.desktop")
}

private fun enableLinuxAutostart(): Boolean {
    val command = currentLaunchCommand() ?: return false
    val file = linuxDesktopFile()
    file.parentFile?.mkdirs()
    file.writeText(
        """
        [Desktop Entry]
        Type=Application
        Name=Calendar Reminder
        Exec=$command
        X-GNOME-Autostart-enabled=true
        """.trimIndent() + "\n"
    )
    return true
}

private fun disableLinuxAutostart(): Boolean {
    val file = linuxDesktopFile()
    return !file.exists() || file.delete()
}

private fun escapeXml(value: String): String {
    return value
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")
}
