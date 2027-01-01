
package ir.modiryar.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ir.modiryar.app.data.Employee

@Composable
fun EmployeeDetailsDialog(
    employee: Employee? = null,
    onDismiss: () -> Unit,
    onSave: (Employee) -> Unit
) {
    val base = employee ?: Employee()

    val labels = listOf(
        "کد ملی",
        "کد پرسنلی",
        "نام",
        "نام خانوادگی",
        "نام پدر",
        "جنسیت",
        "شماره موبایل",
        "مدرک تحصیلی",
        "رشته تحصیلی",
        "سمت",
        "کد مدرسه",
        "شهر محل تولد",
        "تاریخ تولد (شمسی)",
        "تاریخ استخدام (شمسی)",
        "محل کار",
        "نوع تأهل",
        "تعداد فرزند",
        "نوع بیمه",
        "سابقه خدمت",
        "وضعیت ایثارگری",
        "وضعیت جاری",
        "نام واحد سازمانی",
        "شماره حساب",
        "شماره شبا"
    )

    val values = remember(employee?.id) {
        mutableStateListOf(
            base.nationalCode,
            base.personnelCode,
            base.firstName,
            base.lastName,
            base.fatherName,
            base.gender,
            base.phone,
            base.education,
            base.fieldOfStudy,
            base.jobTitle,
            base.schoolCode,
            base.birthCity,
            base.birthDateJalali,
            base.hireDateJalali,
            base.workplace,
            base.maritalStatus,
            if (base.childrenCount == 0) "" else base.childrenCount.toString(),
            base.insuranceType,
            base.serviceRecord,
            base.isargariStatus,
            base.currentStatus,
            base.organizationalUnit,
            base.accountNumber,
            base.iban
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (employee == null) "ثبت همکار جدید"
                else "ویرایش اطلاعات همکار"
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                labels.forEachIndexed { index, label ->
                    OutlinedTextField(
                        value = values[index],
                        onValueChange = { values[index] = it },
                        label = { Text(label) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val savedEmployee = base.copy(
                        nationalCode = values[0].trim(),
                        personnelCode = values[1].trim(),
                        firstName = values[2].trim(),
                        lastName = values[3].trim(),
                        fatherName = values[4].trim(),
                        gender = values[5].trim(),
                        phone = values[6].trim(),
                        education = values[7].trim(),
                        fieldOfStudy = values[8].trim(),
                        jobTitle = values[9].trim(),
                        schoolCode = values[10].trim(),
                        birthCity = values[11].trim(),
                        birthDateJalali = values[12].trim(),
                        hireDateJalali = values[13].trim(),
                        workplace = values[14].trim(),
                        maritalStatus = values[15].trim(),
                        childrenCount = values[16].toIntOrNull() ?: 0,
                        insuranceType = values[17].trim(),
                        serviceRecord = values[18].trim(),
                        isargariStatus = values[19].trim(),
                        currentStatus = values[20].trim(),
                        organizationalUnit = values[21].trim(),
                        accountNumber = values[22].trim(),
                        iban = values[23].trim()
                    )

                    onSave(savedEmployee)
                }
            ) {
                Text("ذخیره")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف")
            }
        }
    )
}
