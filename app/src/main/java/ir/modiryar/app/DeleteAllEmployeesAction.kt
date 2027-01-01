
package ir.modiryar.app

import android.widget.Toast
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import ir.modiryar.app.data.AppDatabase
import kotlinx.coroutines.launch

@Composable
fun DeleteAllEmployeesAction(
    db: AppDatabase,
    employeeCount: Int
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var confirmationStep by remember { mutableIntStateOf(0) }
    var deleting by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        Text("تعداد همکاران: $employeeCount")

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedButton(
            onClick = { confirmationStep = 1 },
            enabled = employeeCount > 0 && !deleting,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("حذف همه کارکنان")
        }
    }

    if (confirmationStep == 1) {
        AlertDialog(
            onDismissRequest = {
                if (!deleting) confirmationStep = 0
            },
            title = {
                Text("تأیید مرحله اول")
            },
            text = {
                Text(
                    "تعداد $employeeCount کارمند در فهرست وجود دارد. " +
                        "آیا می‌خواهید همه کارکنان حذف شوند؟ " +
                        "یادداشت‌ها و یادآورها حفظ خواهند شد."
                )
            },
            confirmButton = {
                Button(
                    onClick = { confirmationStep = 2 }
                ) {
                    Text("ادامه")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { confirmationStep = 0 }
                ) {
                    Text("انصراف")
                }
            }
        )
    }

    if (confirmationStep == 2) {
        AlertDialog(
            onDismissRequest = {
                if (!deleting) confirmationStep = 0
            },
            title = {
                Text("تأیید نهایی حذف")
            },
            text = {
                Text(
                    "این عملیات قابل بازگشت نیست. " +
                        "همه $employeeCount کارمند حذف می‌شوند. " +
                        "یادداشت‌ها و یادآورها پاک نخواهند شد. " +
                        "آیا از حذف نهایی مطمئن هستید؟"
                )
            },
            confirmButton = {
                Button(
                    enabled = !deleting,
                    onClick = {
                        deleting = true

                        scope.launch {
                            try {
                                db.employees().deleteAll()

                                Toast.makeText(
                                    context,
                                    "همه کارکنان حذف شدند.",
                                    Toast.LENGTH_LONG
                                ).show()

                                confirmationStep = 0
                            } catch (e: Exception) {
                                Toast.makeText(
                                    context,
                                    "خطا در حذف کارکنان: ${e.message}",
                                    Toast.LENGTH_LONG
                                ).show()
                            } finally {
                                deleting = false
                            }
                        }
                    }
                ) {
                    Text(if (deleting) "در حال حذف..." else "حذف نهایی همه کارکنان")
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !deleting,
                    onClick = { confirmationStep = 0 }
                ) {
                    Text("انصراف")
                }
            }
        )
    }
}

