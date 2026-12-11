package cn.campus.ledger.entry

import android.app.Activity
import android.app.AlertDialog
import android.app.DatePickerDialog
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.RadioGroup
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import cn.campus.ledger.R
import cn.campus.ledger.Ui
import cn.campus.ledger.data.Bill
import cn.campus.ledger.data.LedgerDao
import cn.campus.ledger.data.LedgerDb
import cn.campus.ledger.data.Money
import java.time.LocalDate

/**
 * 记一笔 / 编辑账单共用的一张表单。
 * 无 BILL_ID 为新增，有则为编辑；金额走 Money.parse 校验，保存和删除都在后台线程完成。
 */
class EntryActivity : Activity() {
    private var bill = Bill()
    private var day = LocalDate.now()
    private lateinit var amount: EditText
    private lateinit var note: EditText
    private lateinit var type: RadioGroup
    private lateinit var category: Spinner
    private lateinit var dateButton: Button
    private lateinit var save: Button
    private lateinit var delete: Button
    private lateinit var dao: LedgerDao
    private var ready = false
    private var busy = false

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        setContentView(R.layout.activity_entry)
        Ui.insets(findViewById(R.id.editor_scroll))
        dao = LedgerDb.get(this)
        val id = intent.getLongExtra(BILL_ID, 0)
        amount = findViewById(R.id.amount)
        note = findViewById(R.id.note)
        category = findViewById(R.id.category)
        type = findViewById(R.id.type)
        dateButton = findViewById(R.id.day)
        save = findViewById(R.id.save)
        delete = findViewById(R.id.delete)
        findViewById<TextView>(R.id.heading).text = if (id == 0L) "记一笔" else "编辑账单"
        type.setOnCheckedChangeListener { _, _ -> setCategories("") }
        dateButton.setOnClickListener { chooseDate() }
        save.setOnClickListener { save() }
        delete.setOnClickListener { confirmDelete() }
        findViewById<View>(R.id.cancel).setOnClickListener { finish() }

        // 三种入口：旋转后恢复草稿 / 新增（默认今天）/ 编辑（先读库再回填）。
        val savedDay = state?.getString("form_day")
        when {
            savedDay != null -> {
                bill.id = id
                day = LocalDate.parse(savedDay)
                populate(
                    state.getBoolean("form_income"), state.getString("form_category").orEmpty(),
                    state.getString("form_amount").orEmpty(), state.getString("form_note").orEmpty()
                )
            }
            id == 0L -> {
                intent.getStringExtra(DEFAULT_DAY)?.let { day = LocalDate.parse(it) }
                populate(false, expenses[0], "", "")
            }
            else -> {
                findViewById<View>(R.id.form).visibility = View.INVISIBLE
                LedgerDb.run({ dao.bill(id) }, { loaded ->
                    if (!isFinishing && !isDestroyed) {
                        if (loaded == null) {
                            finish()
                        } else {
                            bill = loaded
                            day = LocalDate.parse(loaded.day)
                            populate(loaded.income, loaded.category, Money.format(loaded.cents), loaded.note)
                        }
                    }
                }, {
                    notifyUser("读取账单失败")
                    finish()
                })
            }
        }
    }

    private fun populate(income: Boolean, selected: String, value: String, memo: String) {
        type.check(if (income) R.id.income else R.id.expense)
        setCategories(selected)
        amount.setText(value)
        note.setText(memo)
        dateButton.text = day.toString()
        delete.visibility = if (bill.id == 0L) View.GONE else View.VISIBLE
        findViewById<View>(R.id.form).visibility = View.VISIBLE
        ready = true
    }

    /** 收支类型切换时重建下拉：收入用 incomes，支出用 expenses。 */
    private fun setCategories(selected: String) {
        val items = if (type.checkedRadioButtonId == R.id.income) incomes else expenses
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, items)
        category.adapter = adapter
        category.setSelection(adapter.getPosition(selected).coerceAtLeast(0))
    }

    private fun chooseDate() {
        DatePickerDialog(this, { _, year, month, dayOfMonth ->
            day = LocalDate.of(year, month + 1, dayOfMonth)
            dateButton.text = day.toString()
        }, day.year, day.monthValue - 1, day.dayOfMonth).show()
    }

    /** 校验金额后用 copy 组装新对象；id 为 0 走新增，否则走更新。 */
    private fun save() {
        if (!ready || busy) return
        val cents = try {
            Money.parse(amount.text.toString().trim())
        } catch (_: IllegalArgumentException) {
            amount.error = "金额须大于零，最多八位整数和两位小数"
            amount.requestFocus()
            return
        }
        val edited = bill.copy(
            cents = cents, income = type.checkedRadioButtonId == R.id.income,
            category = category.selectedItem as String, day = day.toString(),
            note = note.text.toString().trim()
        )
        setBusy(true)
        LedgerDb.run({
            if (edited.id == 0L) dao.add(edited) > 0 else dao.update(edited) == 1
        }, { updated ->
            if (!updated) notifyUser("这笔账单已被删除")
            finish()
        }, ::writeFailed)
    }

    private fun confirmDelete() {
        if (busy || !ready) return
        AlertDialog.Builder(this)
            .setTitle("删除这笔账单？")
            .setMessage("${category.selectedItem}  ¥${amount.text}")
            .setNegativeButton("取消", null)
            .setPositiveButton("删除") { _, _ ->
                setBusy(true)
                LedgerDb.run({ dao.remove(bill) }, { finish() }, ::writeFailed)
            }.show()
    }

    private fun setBusy(value: Boolean) {
        busy = value
        save.isEnabled = !value
        delete.isEnabled = !value
    }

    private fun writeFailed() {
        if (isFinishing || isDestroyed) return
        setBusy(false)
        notifyUser("保存更改失败，请重试")
    }

    private fun notifyUser(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    override fun onSaveInstanceState(out: Bundle) {
        super.onSaveInstanceState(out)
        if (!ready) return
        out.putBoolean("form_income", type.checkedRadioButtonId == R.id.income)
        out.putString("form_amount", amount.text.toString())
        out.putString("form_category", category.selectedItem as String)
        out.putString("form_day", day.toString())
        out.putString("form_note", note.text.toString())
    }

    companion object {
        const val BILL_ID = "bill_id"
        const val DEFAULT_DAY = "default_day"
        private val expenses = arrayOf("餐饮", "交通", "学习", "日用", "其他")
        private val incomes = arrayOf("生活费", "兼职", "其他")
    }
}
