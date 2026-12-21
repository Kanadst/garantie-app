package at.kanadst.garantie.logik

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import at.kanadst.garantie.MainActivity
import at.kanadst.garantie.R
import at.kanadst.garantie.data.Speicher
import java.time.LocalDate
import java.util.concurrent.TimeUnit

const val VORLAUF_TAGE = 30L
private const val KANAL = "fristen"
private const val MONAT_MS = 30L * 24 * 3600 * 1000

fun einstellungen(context: Context) =
    context.getSharedPreferences("einstellungen", Context.MODE_PRIVATE)

/** Läuft einmal täglich im Hintergrund und erinnert an ablaufende Fristen und an das Backup. */
class ErinnerungsWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        Speicher.init(applicationContext)
        pruefe(applicationContext)
        return Result.success()
    }

    companion object {
        fun planen(context: Context) {
            val anfrage = PeriodicWorkRequestBuilder<ErinnerungsWorker>(1, TimeUnit.DAYS).build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork("fristen", ExistingPeriodicWorkPolicy.KEEP, anfrage)
        }

        fun pruefe(context: Context) {
            val heute = LocalDate.now()
            for (g in Speicher.geraete.value) {
                for (f in g.fristen()) {
                    val schluessel = "${f.schluessel}:${f.ende}"
                    if (schluessel in g.erinnert) continue
                    if (!heute.isBefore(f.ende.minusDays(VORLAUF_TAGE)) && !heute.isAfter(f.ende)) {
                        zeige(
                            context,
                            (g.id + schluessel).hashCode(),
                            "${g.name}: ${f.titel} endet am ${f.ende.text()}",
                            f.hinweis,
                            g.id,
                        )
                        Speicher.markiereErinnert(g.id, schluessel)
                    }
                }
            }

            val prefs = einstellungen(context)
            val jetzt = System.currentTimeMillis()
            val letzterExport = prefs.getLong("letzterExport", 0L)
            val letzteErinnerung = prefs.getLong("letzteBackupErinnerung", 0L)
            if (Speicher.geraete.value.isNotEmpty() && jetzt - letzterExport > MONAT_MS && jetzt - letzteErinnerung > MONAT_MS) {
                zeige(
                    context, 4711, "Zeit für ein Backup",
                    "Exportiere deine Garantien als ZIP-Datei (Einstellungen → Backup) und speichere sie außerhalb des Handys.",
                    null,
                )
                prefs.edit().putLong("letzteBackupErinnerung", jetzt).apply()
            }
        }

        @SuppressLint("MissingPermission")
        private fun zeige(context: Context, id: Int, titel: String, text: String, geraetId: String?) {
            val nm = context.getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(
                NotificationChannel(KANAL, "Fristen und Erinnerungen", NotificationManager.IMPORTANCE_DEFAULT)
            )
            if (Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) return

            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                if (geraetId != null) putExtra("geraetId", geraetId)
            }
            val pending = PendingIntent.getActivity(
                context, id, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            val n = NotificationCompat.Builder(context, KANAL)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(titel)
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setContentIntent(pending)
                .setAutoCancel(true)
                .build()
            NotificationManagerCompat.from(context).notify(id, n)
        }
    }
}
