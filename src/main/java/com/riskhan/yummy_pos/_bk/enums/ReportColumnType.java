package com.riskhan.yummy_pos._bk.enums;

/**
 * How a value is shown. PERIOD is a day or month, such as 2026-12-19 or 2026-12.
 * QUANTITY and UNIT_COST are per base unit, and their row has a `unit`.
 */
public enum ReportColumnType {

	TEXT, PERIOD, DATETIME, NUMBER, MONEY, PERCENT, QUANTITY, UNIT_COST

}
