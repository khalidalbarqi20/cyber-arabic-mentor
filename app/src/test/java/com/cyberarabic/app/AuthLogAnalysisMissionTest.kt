package com.cyberarabic.app

import org.junit.Assert.*
import org.junit.Test

class AuthLogAnalysisMissionTest {
    private fun engine() = MissionEngine.fromJson("""{"schemaVersion":1,"id":"auth-log-analysis-001","title":"تحليل سجلات الدخول واكتشاف التخمين","domain":"SOC وتحليل السجلات","level":"مبتدئ","description":"حلّل سجل دخول وهمياً، اربط محاولات الفشل بعنوان مصدر واحد، أثبت نمط التخمين، ثم طبّق إجراء احتواء وتحقق من السجل بعد المعالجة.","hints":[{"discover":"ابدأ بـ ls -la /var/log للتعرف على السجلات المتاحة.","analyze":"استخدم grep -n \"Failed password\" /var/log/auth.log للعثور على محاولات الدخول الفاشلة، ثم اقرأ السجل كاملاً باستخدام cat.","exploit":"بعد ملاحظة تكرار المحاولات من المصدر نفسه، نفّذ lab simulate-bruteforce لإثبات النمط داخل المحاكاة.","remediate":"نفّذ lab contain-source لتطبيق الاحتواء الافتراضي على المصدر المشبوه.","verify":"ابحث مجدداً عن Failed password وتأكد من اختفاء أحداث المصدر المحتوى، ثم نفّذ lab verify.","report":"أنشئ ملخص التحقيق باستخدام lab report.","complete":"اكتمل التحقيق الافتراضي. راجع التقرير والأدلة."}],"world":{"files":{"/home/analyst/README.txt":"CyberArabic SOC Lab\\nمصدر السجل: /var/log/auth.log\\nكل الأحداث وعناوين IP تجريبية ومولّدة لهذا المختبر.","/var/log/auth.log":"Dec 04 09:00:12 server sshd[101]: Accepted publickey for analyst from 10.10.20.15 port 51022 ssh2\\nDec 04 09:02:01 server sshd[108]: Failed password for invalid user admin from 10.10.20.77 port 51101 ssh2\\nDec 04 09:02:04 server sshd[109]: Failed password for invalid user admin from 10.10.20.77 port 51102 ssh2\\nDec 04 09:02:08 server sshd[110]: Failed password for invalid user root from 10.10.20.77 port 51103 ssh2\\nDec 04 09:02:13 server sshd[111]: Failed password for analyst from 10.10.20.77 port 51104 ssh2\\nDec 04 09:03:20 server sshd[115]: Accepted publickey for analyst from 10.10.20.15 port 51025 ssh2\\nDec 04 09:05:00 server sshd[119]: Failed password for invalid user guest from 10.10.20.88 port 51200 ssh2"}},"triggers":[{"command":"ls","path":"/var/log","fromPhase":"DISCOVER","setFlag":"logs_discovered","evidence":"soc:log_source_found","nextPhase":"ANALYZE"},{"command":"grep","path":"/var/log/auth.log","contains":"Failed password","fromPhase":"ANALYZE","setFlag":"failed_logins_found","evidence":"soc:failed_logins"},{"command":"cat","path":"/var/log/auth.log","fromPhase":"ANALYZE","setFlag":"auth_log_reviewed","evidence":"soc:auth_log_reviewed","nextPhase":"EXPLOIT"}],"actions":{"simulate-bruteforce":{"requiresPhase":"EXPLOIT","requiresFlags":["failed_logins_found","auth_log_reviewed"],"setFlags":["bruteforce_confirmed"],"evidence":["soc:repeated_source_confirmed"],"nextPhase":"REMEDIATE","blockedMessage":"اعثر على محاولات الفشل واقرأ سجل الدخول أولاً.","output":"تحليل محاكاة: رُصدت 4 محاولات فاشلة خلال 12 ثانية من المصدر 10.10.20.77 مع استهداف حسابات متعددة. هذا نمط تخمين محتمل داخل بيانات التدريب، وليس حكماً قطعياً على حادث حقيقي."},"contain-source":{"requiresPhase":"REMEDIATE","requiresFlags":["bruteforce_confirmed"],"fileUpdates":{"/var/log/auth.log":"Dec 04 09:00:12 server sshd[101]: Accepted publickey for analyst from 10.10.20.15 port 51022 ssh2\\nDec 04 09:03:20 server sshd[115]: Accepted publickey for analyst from 10.10.20.15 port 51025 ssh2\\nDec 04 09:05:00 server sshd[119]: Failed password for invalid user guest from 10.10.20.88 port 51200 ssh2"},"setFlags":["source_contained"],"evidence":["soc:source_10_10_20_77_contained"],"nextPhase":"VERIFY","blockedMessage":"أثبت نمط التخمين أولاً قبل تنفيذ الاحتواء.","output":"تم الاحتواء في المحاكاة: أزيلت أحداث المصدر 10.10.20.77 من السجل النشط لتمثيل إجراء حظر المصدر. لم يتم تعديل أي جدار ناري أو نظام حقيقي."},"verify":{"requiresPhase":"VERIFY","requiresFlags":["source_contained"],"verify":{"file":"/var/log/auth.log","mustNotContain":"10.10.20.77","requiresFlag":"source_contained"},"setFlags":["verified"],"evidence":["soc:source_absent_after_containment"],"nextPhase":"REPORT","failedMessage":"ما زال عنوان المصدر المشبوه موجوداً في السجل. راجع إجراء الاحتواء.","output":"نجح التحقق: لا يظهر المصدر 10.10.20.77 في السجل النشط بعد الاحتواء."},"report":{"requiresPhase":"REPORT","requiresFlags":["verified"],"setFlags":["report_created"],"nextPhase":"COMPLETE","output":"تقرير SOC:\\n- المصدر: /var/log/auth.log (بيانات تدريب).\\n- النمط: محاولات دخول فاشلة متكررة من 10.10.20.77.\\n- التقييم: نمط تخمين محتمل؛ يلزم سياق إضافي قبل تصنيف حادث واقعي.\\n- الإجراء: احتواء افتراضي للمصدر.\\n- التحقق: اختفاء المصدر من السجل النشط.\\nالنطاق: محاكاة محلية فقط."}},"safety":{"execution":"simulated_only","network":false,"host_filesystem":false,"real_credentials":false}}""")

    @Test fun investigationRequiresLogDiscoveryAnalysisAndContainment() {
        val e = engine()
        assertTrue(e.execute("ls -la /var/log").output.contains("auth.log"))
        assertEquals(MissionPhase.ANALYZE, e.currentPhase)
        assertTrue(e.execute("grep -n \"Failed password\" /var/log/auth.log").output.contains("10.10.20.77"))
        assertEquals(MissionPhase.ANALYZE, e.currentPhase)
        e.execute("cat /var/log/auth.log")
        assertEquals(MissionPhase.EXPLOIT, e.currentPhase)
        assertTrue(e.execute("lab simulate-bruteforce").output.contains("4 محاولات"))
        assertEquals(MissionPhase.REMEDIATE, e.currentPhase)
        e.execute("lab contain-source")
        assertEquals(MissionPhase.VERIFY, e.currentPhase)
        assertTrue(e.execute("grep -n \"10.10.20.77\" /var/log/auth.log").output.contains("لم توجد مطابقة"))
        assertTrue(e.execute("lab verify").output.contains("نجح التحقق"))
        assertEquals(MissionPhase.REPORT, e.currentPhase)
        assertTrue(e.execute("lab report").output.contains("تقرير SOC"))
        assertTrue(e.isComplete)
    }

    @Test fun cannotSimulateOrContainBeforePrerequisites() {
        val e = engine()
        assertTrue(e.execute("lab simulate-bruteforce").output.contains("اعثر"))
        assertEquals(MissionPhase.DISCOVER, e.currentPhase)
        e.execute("ls -la /var/log")
        assertTrue(e.execute("lab contain-source").output.contains("أثبت"))
        assertEquals(MissionPhase.ANALYZE, e.currentPhase)
    }

    @Test fun shellChainingIsRejectedAndDoesNotChangeMission() {
        val e = engine()
        assertTrue(e.execute("ls; cat /var/log/auth.log").output.contains("رُفضت"))
        assertEquals(MissionPhase.DISCOVER, e.currentPhase)
    }
}
