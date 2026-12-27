# Formulas (verified from `salary.xlsx`)

Source workbook: `salary.xlsx` (3 sheets: `সেটআপ`, `দৈনিক হাজিরা`, `সারাংশ ও কর্তন`).

## 1. Settings (Defaults)
| Field | Default | Excel Cell |
|---|---|---|
| Basic Salary | 11040 | `সেটআপ!B4` |
| House Rent | `basic * 0.5` (5520) | `সেটআপ!B5` |
| Medical | 750 | `সেটআপ!B6` |
| Transport | 450 | `সেটআপ!B7` |
| Food | 1250 | `সেটআপ!B8` |
| Working Days | 26 | `সেটআপ!B9` |
| Attendance Bonus | 825 | `সেটআপ!B10` |
| Daily Duty Hours | 8 | `সেটআপ!B12` |
| OT Multiplier | 2 | `সেটআপ!B13` |
| Base Hours | 208 | `সেটআপ!B14` |
| Night Bill / night | 100 | `সেটআপ!B15` |
| Tiffin Bill / day | 27 | `সেটআপ!B16` |
| PF % | 8% | `সেটআপ!B29` |
| Revenue Tax % | 0% | `সেটআপ!B31` |

## 2. Derived Rates
- `gross = basic + houseRent + medical + transport + food` (`19010`)
- `dayRate = gross / workingDays` (`19010 / 26 = 731.153846...`)
- `otRate = basic / baseHours * otMultiplier` (`11040 / 208 * 2 = 106.153846...`)
  - *Note:* The comment text in `সেটআপ!A22` contains a typo (`÷ ২×`), while the actual formula in `B20` is `=B4/B14*B13` (`× 2`).
- `absentDeduction = basic / 30` (`368`)
- `pf = basic * pfPercent / 100` (`883.20`)
- `tax = basic * taxPercent / 100` (`0`)

## 3. Daily Pay
- `কাজ করেছি`, `সিক লিভ`, `ক্যাজুয়াল লিভ`, `পেইড হলিডে`, `বিকল্প ছুটি ডিউটি` -> `+dayRate`
- `অনুপস্থিত` -> `-absentDeduction`
- `সাপ্তাহিক ছুটি`, `শিপমেন্ট ডিউটি`, unselected -> `0`
- `otPay = otHours * otRate`
- `nightPay = if (nightDuty) nightBill else 0`
- `tiffinPay = if (tiffin) tiffinBill else 0`
- `dayTotal = dailyPay + otPay + nightPay + tiffinPay`

## 4. Monthly Summary
- `attendanceBonus = if (absentCount > 0) 0 else settings.attendanceBonus`
- `earnings = sum(dailyPay) + attendanceBonus + arrears + sum(otPay) + sum(nightPay) + sum(tiffinPay)`
- `deductions = shortHoursDeduction + pfLoan + pf + tax`
- `net = earnings - deductions - weeklyAdvance - apanBazar`
