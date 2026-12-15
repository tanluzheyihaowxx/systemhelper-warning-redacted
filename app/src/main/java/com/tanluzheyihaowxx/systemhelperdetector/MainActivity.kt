package com.tanluzheyihaowxx.systemhelperdetector

import android.app.Activity
import android.content.ClipData
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.security.MessageDigest

class MainActivity : Activity() {
    private val targetPackage = "com.mobiletools.systemhelper"
    private val expectedCertificate = "87:4B:8C:A2:29:7F:53:A3:73:B1:B9:35:C1:34:CB:0E:B1:FF:73:81:E5:44:91:B8:8C:64:3A:6B:9C:46:DB:77"
    private lateinit var resultView: TextView
    private var latestReport = "尚未执行检测。"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildScreen()
        scanDevice()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(26), dp(22), dp(24))
            setBackgroundColor(Color.rgb(245, 248, 252))
        }

        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val title = TextView(this).apply {
            text = "SystemHelper 检测助手"
            textSize = 25f
            setTextColor(Color.rgb(22, 47, 79))
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
        content.addView(title)

        val subtitle = TextView(this).apply {
            text = "本地设备自查 · 不上传任何设备数据"
            textSize = 14f
            setTextColor(Color.rgb(91, 108, 128))
            setPadding(0, dp(8), 0, dp(18))
        }
        content.addView(subtitle)

        val scanButton = Button(this).apply {
            text = "重新检测"
            isAllCaps = false
            setOnClickListener { scanDevice() }
        }
        content.addView(scanButton)

        resultView = TextView(this).apply {
            textSize = 14f
            setTextColor(Color.rgb(35, 48, 65))
            setPadding(dp(16), dp(18), dp(16), dp(18))
            setBackgroundColor(Color.WHITE)
            setLineSpacing(dp(5).toFloat(), 1f)
        }
        val resultParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(18) }
        content.addView(resultView, resultParams)

        val shareButton = Button(this).apply {
            text = "分享 / 导出检测报告"
            isAllCaps = false
            setOnClickListener { shareReport() }
        }
        val shareParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(14) }
        content.addView(shareButton, shareParams)

        val footer = TextView(this).apply {
            text = "说明：普通应用权限受 Android 系统限制。本工具不尝试读取其他应用的私有数据、聊天内容或系统级任务队列。检测结论仅供排查参考。"
            textSize = 12f
            setTextColor(Color.rgb(105, 117, 132))
            setPadding(0, dp(20), 0, 0)
        }
        content.addView(footer)

        scroll.addView(content)
        root.addView(scroll)
        setContentView(root)
    }

    private fun scanDevice() {
        val report = StringBuilder()
        report.appendLine("检测时间：${java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())}")
        report.appendLine("设备：${Build.MANUFACTURER} ${Build.MODEL}")
        report.appendLine("Android：${Build.VERSION.RELEASE}（API ${Build.VERSION.SDK_INT}）")
        report.appendLine("目标包名：$targetPackage")
        report.appendLine()

        val packageInfo = try {
            if (Build.VERSION.SDK_INT >= 33) {
                packageManager.getPackageInfo(
                    targetPackage,
                    PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                packageManager.getPackageInfo(targetPackage, PackageManager.GET_SIGNING_CERTIFICATES)
            }
        } catch (_: PackageManager.NameNotFoundException) {
            null
        } catch (e: Exception) {
            report.appendLine("检测异常：${e.javaClass.simpleName}: ${e.message}")
            null
        }

        if (packageInfo == null) {
            report.appendLine("检测结果：未发现目标应用")
            report.appendLine()
            report.appendLine("说明：当前系统未向本工具提供该包的安装信息。")
            report.appendLine("这不代表设备上不存在名称相似或经过修改的其他应用。")
            latestReport = report.toString()
            resultView.text = latestReport
            return
        }

        val appInfo = packageInfo.applicationInfo
        val systemApp = appInfo != null &&
            (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
        val updatedSystemApp = appInfo != null &&
            (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
        val apkPath = appInfo?.sourceDir ?: "系统未返回"
        val enabled = appInfo?.enabled ?: false
        val versionName = packageInfo.versionName ?: "未知"
        val versionCode = if (Build.VERSION.SDK_INT >= 28) {
            packageInfo.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            packageInfo.versionCode.toLong()
        }

        val certDigests = getCertificateDigests(packageInfo)
        val certMatches = certDigests.any { it.equals(expectedCertificate, ignoreCase = true) }

        val installer = try {
            if (Build.VERSION.SDK_INT >= 30) {
                packageManager.getInstallSourceInfo(targetPackage).installingPackageName ?: "未知 / 系统预装"
            } else {
                @Suppress("DEPRECATION")
                packageManager.getInstallerPackageName(targetPackage) ?: "未知 / 系统预装"
            }
        } catch (_: Exception) {
            "系统未提供"
        }

        report.appendLine("检测结果：已发现目标应用")
        report.appendLine("应用名称：${appInfo?.loadLabel(packageManager) ?: "SystemHelper"}")
        report.appendLine("版本名称：$versionName")
        report.appendLine("版本代码：$versionCode")
        report.appendLine("启用状态：${if (enabled) "已启用" else "已停用"}")
        report.appendLine("应用类型：${when { updatedSystemApp -> "系统应用更新版"; systemApp -> "系统 / 预装应用"; else -> "普通安装应用" }}")
        report.appendLine("APK 路径：$apkPath")
        report.appendLine("安装来源：$installer")
        report.appendLine()
        report.appendLine("签名证书 SHA-256：")
        if (certDigests.isEmpty()) {
            report.appendLine("无法读取签名证书")
        } else {
            certDigests.forEach { report.appendLine(it) }
        }
        report.appendLine()
        report.appendLine("与仓库记录的证书指纹：${if (certMatches) "匹配" else "不匹配 / 无法确认"}")
        report.appendLine()
        report.appendLine("风险提示：")
        report.appendLine("• 发现目标包名不等于已证明其正在采集或上传数据。")
        report.appendLine("• 证书指纹匹配只能作为身份线索，不能单独证明软件归属或行为。")
        report.appendLine("• 本工具当前不具备读取系统 Alarm / Job 队列及其他应用完整进程状态的权限。")
        report.appendLine("• 未执行清除、禁用、卸载或网络拦截操作。")

        latestReport = report.toString()
        resultView.text = latestReport
    }

    private fun getCertificateDigests(info: android.content.pm.PackageInfo): List<String> {
        return try {
            val signatures = if (Build.VERSION.SDK_INT >= 28) {
                info.signingInfo?.apkContentsSigners?.toList().orEmpty()
            } else {
                @Suppress("DEPRECATION")
                info.signatures?.toList().orEmpty()
            }
            signatures.map { signature ->
                val digest = MessageDigest.getInstance("SHA-256").digest(signature.toByteArray())
                digest.joinToString(":") { byte -> "%02X".format(byte) }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun shareReport() {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "SystemHelper 设备检测报告")
            putExtra(Intent.EXTRA_TEXT, latestReport)
            clipData = ClipData.newPlainText("检测报告", latestReport)
        }
        startActivity(Intent.createChooser(intent, "导出检测报告"))
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
