// SPDX-License-Identifier: GPL-2.0-only
package ru.orangesoftware.financisto.utils;

import android.content.Context;

import androidx.annotation.NonNull;

import java.text.DateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedList;

import ru.orangesoftware.financisto.R;
import ru.orangesoftware.financisto.datetime.DateUtils;
import ru.orangesoftware.financisto.datetime.Period;
import ru.orangesoftware.financisto.datetime.PeriodType;
import timber.log.Timber;

public class RecurUtils {

	private static final long DAY_IN_MS = 24*60*60*1000L;	

	public interface Layoutable {
		int getLayoutId();
	}
	
	public enum RecurInterval implements Layoutable, LocalizableEnum, PersistableEnum {
		NO_RECUR(0, R.string.recur_interval_no_recur, "NO_RECUR"),
		EVERY_X_DAY(R.layout.recur_every_x_day, R.string.recur_interval_every_x_day, "EVERY_X_DAY"),
		DAILY(0, R.string.recur_interval_daily, "DAILY"),
		WEEKLY(R.layout.recur_weekly, R.string.recur_interval_weekly, "WEEKLY"){
			@Override
			public Period next(long startDate) {
				Calendar c = Calendar.getInstance();
				c.setTimeInMillis(startDate);
				startDate = DateUtils.startOfDay(c).getTimeInMillis();
				c.add(Calendar.DAY_OF_MONTH, 6);
				long endDate = DateUtils.endOfDay(c).getTimeInMillis();
				return new Period(PeriodType.CUSTOM, startDate, endDate);
			}
		},		
		MONTHLY(0, R.string.recur_interval_monthly, "MONTHLY"){
			@Override
			public Period next(long startDate) {
				Calendar c = Calendar.getInstance();
				c.setTimeInMillis(startDate);
				startDate = DateUtils.startOfDay(c).getTimeInMillis();
				c.add(Calendar.MONTH, 1);
				c.add(Calendar.DAY_OF_MONTH, -1);
				long endDate = DateUtils.endOfDay(c).getTimeInMillis();
				return new Period(PeriodType.CUSTOM, startDate, endDate);
			}
		},
		SEMI_MONTHLY(R.layout.recur_semi_monthly, R.string.recur_interval_semi_monthly, "SEMI_MONTHLY"),
		YEARLY(0, R.string.recur_interval_yearly, "YEARLY");		
		
		private final int layoutId;
		private final int titleId;
		private final String dbCode;
		
		RecurInterval(int layoutId, int titleId, String dbCode) {
			this.layoutId = layoutId;
			this.titleId = titleId;
			this.dbCode = dbCode;
		}

		@Override
		public int getLayoutId() {
			return layoutId;
		}
		
		@Override
		public int getTitleId() {
			return titleId;
		}

		@NonNull
		@Override
		public String getName() {
			return name();
		}

		@NonNull
		@Override
		public String getDbCode() {
			return dbCode;
		}

		public static RecurInterval fromCodeOrNull(String raw) {
			return PersistableEnums.fromCodeOrNull(values(), raw);
		}

		@NonNull
		public static RecurInterval fromCode(String raw) {
			return PersistableEnums.fromCode(values(), raw, NO_RECUR, "RecurInterval");
		}

		public Period next(long startDate) {
			throw new UnsupportedOperationException();
		}
	}

	public enum RecurPeriod implements Layoutable, LocalizableEnum, PersistableEnum {
		STOPS_ON_DATE(R.layout.recur_stops_on_date, R.string.recur_stops_on_date, "STOPS_ON_DATE"){
			@Override
			public String toSummary(Context context, long param) {
				DateFormat df = DateUtils.getShortDateFormat(context);
				return String.format(context.getString(R.string.recur_stops_on_date_summary), df.format(new Date(param)));
			}			
			@Override
			public Period[] repeat(RecurInterval interval, long startDate, long periodParam) {
				if (startDate > periodParam) {
					return new Period[0];
				}
				LinkedList<Period> periods = new LinkedList<>();
				long endDate;
				do {
					Period p = interval.next(startDate);
					endDate = p.getEnd();
					periods.add(p);
					if (endDate == Long.MAX_VALUE) {
						break;
					}
					startDate = endDate + 1;
				} while (endDate < periodParam);
				return periods.toArray(new Period[0]);
			}
		},
//		INDEFINITELY(0, R.string.recur_indefinitely){
//			@Override
//			public String toSummary(Context context, long param) {
//				return context.getString(R.string.recur_indefinitely);
//			}
//		},
		EXACTLY_TIMES(R.layout.recur_exactly_n_times, R.string.recur_exactly_n_times, "EXACTLY_TIMES"){
			@Override
			public String toSummary(Context context, long param) {
				return String.format(context.getString(R.string.recur_exactly_n_times_summary), param);
			}
			@Override
			public Period[] repeat(RecurInterval interval, long startDate, long periodParam) {
				LinkedList<Period> periods = new LinkedList<>();
				while (periodParam-- > 0) {
					Period p = interval.next(startDate);
					startDate = p.getEnd() + 1;
					periods.add(p);
				}
				return periods.toArray(new Period[0]);
			}
		};	

		private final int layoutId;
		private final int titleId;
		private final String dbCode;
		
		RecurPeriod(int layoutId, int titleId, String dbCode) {
			this.layoutId = layoutId;
			this.titleId = titleId;
			this.dbCode = dbCode;
		}

		@Override
		public int getLayoutId() {
			return layoutId;
		}

		@Override
		public int getTitleId() {
			return titleId;
		}

		@NonNull
		@Override
		public String getName() {
			return name();
		}

		@NonNull
		@Override
		public String getDbCode() {
			return dbCode;
		}

		public static RecurPeriod fromCodeOrNull(String raw) {
			return PersistableEnums.fromCodeOrNull(values(), raw);
		}

		@NonNull
		public static RecurPeriod fromCode(String raw) {
			return PersistableEnums.fromCode(values(), raw, EXACTLY_TIMES, "RecurPeriod");
		}
		
		public abstract String toSummary(Context context, long param);

		public abstract Period[] repeat(RecurInterval interval, long startDate, long periodParam);
	
	}

	public static abstract class Recur implements Cloneable {
		
		public final RecurInterval interval;
		public long startDate;
		public RecurPeriod period;
		public long periodParam;
		
		protected Recur(RecurInterval interval, HashMap<String, String> values) {
			this.interval = interval;
			this.startDate = getLong(values, "startDate");
			this.period = RecurPeriod.fromCode(values.get("period"));
			if (this.period == RecurPeriod.STOPS_ON_DATE) {
				this.periodParam = getRequiredLong(values, "periodParam");
			} else {
				this.periodParam = getLong(values, "periodParam");
			}
		}
		
		public Recur(RecurInterval interval) {
			this.interval = interval;
			this.startDate = System.currentTimeMillis();
			this.period = RecurPeriod.EXACTLY_TIMES;
			this.periodParam = 1;
		}

		@NonNull
		@Override
		public String toString() {
			StringBuilder sb = new StringBuilder();
			sb.append(interval.getDbCode()).append(",");
			sb.append("startDate=").append(startDate).append(",");
			sb.append("period=").append(period.getDbCode()).append(",");
			sb.append("periodParam=").append(periodParam).append(",");
			toString(sb);
			return sb.toString();
		}

		protected void toString(StringBuilder sb) {
			// do nothing
		}

		@NonNull
		@Override
		public Recur clone() {
			try {
				return (Recur)super.clone();
			} catch (CloneNotSupportedException e) {
				throw new RuntimeException(e);
			}
		}

		public String toString(Context context) {
			DateFormat df = DateUtils.getShortDateFormat(context);
            return context.getString(R.string.recur_repeat_starts_on) + " " +
                    df.format(new Date(startDate)) + ", " +
                    context.getString(interval.titleId) + ", " +
                    period.toSummary(context, periodParam);
		}
		
		//public abstract long getNextRecur(long currentDate);

	}
	
	public static class NoRecur extends Recur {
		
		protected NoRecur(HashMap<String, String> values) {
			super(RecurInterval.NO_RECUR, values);
		}
				
		public NoRecur() {
			super(RecurInterval.NO_RECUR);
		}
	}

	public static class EveryXDay extends Recur {
		
		public int days;

		protected EveryXDay(HashMap<String, String> values) {
			super(RecurInterval.EVERY_X_DAY, values);
			this.days = getInt(values, "days");
		}
		
		public EveryXDay() {
			super(RecurInterval.EVERY_X_DAY);
			this.days = 1;
		}

		@Override
		protected void toString(StringBuilder sb) {
			sb.append("days=").append(days);
		}
		
		//@Override
		public long getNextRecur(long currentDate) {
			if (currentDate <= startDate) {
				return startDate;
			}
			long period = days*DAY_IN_MS;
			long delta = currentDate - startDate;
			long n = delta/period;
			long next = n*period;
			if (next > currentDate) {
				return next;
			} else {
				return next+period;
			}
		}
				
	}
	
	public static class Daily extends Recur {
		
		protected Daily(HashMap<String, String> values) {
			super(RecurInterval.DAILY, values);
		}
				
		public Daily() {
			super(RecurInterval.DAILY);
		}
	}

	public enum DayOfWeek implements PersistableEnum {
		SUN(R.id.daySun, "SUN"), 
		MON(R.id.dayMon, "MON"), 
		TUE(R.id.dayTue, "TUE"), 
		WED(R.id.dayWed, "WED"), 
		THR(R.id.dayThr, "THR"), 
		FRI(R.id.dayFri, "FRI"), 
		SAT(R.id.daySat, "SAT");
		
		public final int checkboxId;
		private final String dbCode;
		
		DayOfWeek(int checkboxId, String dbCode) {
			this.checkboxId = checkboxId;
			this.dbCode = dbCode;
		}

		@NonNull
		@Override
		public String getDbCode() {
			return dbCode;
		}

		public static DayOfWeek fromCodeOrNull(String raw) {
			return PersistableEnums.fromCodeOrNull(values(), raw);
		}

		@NonNull
		public static DayOfWeek fromCode(String raw) {
			return PersistableEnums.fromCode(values(), raw, MON, "DayOfWeek");
		}
		
	}
	
	public static class Weekly extends Recur {
		
		private final EnumSet<DayOfWeek> days;
		
		protected Weekly(HashMap<String, String> values) {
			super(RecurInterval.WEEKLY, values);
			this.days = EnumSet.noneOf(DayOfWeek.class);
			String s = values.get("days");
			if (!Utils.isEmpty(s)) {
				String[] a = s.split(",");
				for (String d : a) {
					DayOfWeek day = DayOfWeek.fromCodeOrNull(d);
					if (day != null) {
						days.add(day);
					} else if (d != null && !d.trim().isEmpty()) {
						Timber.w("Unrecognized persisted DayOfWeek code '%s'; skipping", d);
					}
				}
			}
		}
		
		public Weekly() {
			super(RecurInterval.WEEKLY);
			this.days = EnumSet.allOf(DayOfWeek.class);
			days.remove(DayOfWeek.SAT);
			days.remove(DayOfWeek.SUN);
		}
		
		@Override
		protected void toString(StringBuilder sb) {
			sb.append("days=");
			boolean appendComma = false; 
			for (DayOfWeek d : days) {
				if (appendComma) {
					sb.append(",");
				}
				sb.append(d.getDbCode());
				appendComma = true;
			}
		}

		public boolean isSet(DayOfWeek d) {
			return days.contains(d);
		}
		
		public void set(DayOfWeek d) {
			days.add(d);
		}
				
		public void unset(DayOfWeek d) {
			days.remove(d);
		}
	}

	public static class SemiMonthly extends Recur {
		
		public int firstDay;
		public int secondDay;
		
		protected SemiMonthly(HashMap<String, String> values) {
			super(RecurInterval.SEMI_MONTHLY, values);
			this.firstDay = getInt(values, "firstDay"); 
			this.secondDay = getInt(values, "secondDay");
		}

		public SemiMonthly() {
			super(RecurInterval.SEMI_MONTHLY);
			this.firstDay = 15;
			this.secondDay = 30;
		}

		@Override
		protected void toString(StringBuilder sb) {
			sb.append("firstDay=").append(firstDay).append(",");
			sb.append("secondDay=").append(secondDay).append(",");
		}
		
	}
 
	public static class Monthly extends Recur {
		
		protected Monthly(HashMap<String, String> values) {
			super(RecurInterval.MONTHLY, values);
		}
				
		public Monthly() {
			super(RecurInterval.MONTHLY);
		}

	}

	public static class Yearly extends Recur {
		
		protected Yearly(HashMap<String, String> values) {
			super(RecurInterval.YEARLY, values);
		}
				
		public Yearly() {
			super(RecurInterval.YEARLY);
		}
	}

	public static Recur createFromExtraString(String extra) {
		if (Utils.isEmpty(extra)) {
			return new NoRecur();
		}
		String[] a = extra.split(",");
		RecurInterval interval = RecurInterval.fromCode(a[0]);
		HashMap<String, String> values = toMap(a);
		switch (interval) {
		case NO_RECUR:
			return new NoRecur(values); 
		case EVERY_X_DAY:
			return new EveryXDay(values); 
		case DAILY:
			return new Daily(values);
		case WEEKLY:
			return new Weekly(values);
		case SEMI_MONTHLY:
			return new SemiMonthly(values);
		case MONTHLY:
			return new Monthly(values);
		case YEARLY:
			return new Yearly(values);
		}
		return null;
	}
	
	public static Recur createRecur(RecurInterval interval) {
		
		switch (interval) {
		case NO_RECUR:
			return new NoRecur(); 
		case EVERY_X_DAY:
			return new EveryXDay(); 
		case DAILY:
			return new Daily();
		case WEEKLY:
			return new Weekly();
		case SEMI_MONTHLY:
			return new SemiMonthly();
		case MONTHLY:
			return new Monthly();
		case YEARLY:
			return new Yearly();
		}
		return null;
	}

	private static HashMap<String, String> toMap(String[] a) {
		HashMap<String, String> map = new HashMap<>();
		for (String s : a) {
			String[] kv = s.split("=");
			if (kv.length > 1) {
				map.put(kv[0], kv[1]);
			}
		}
		return map;
	}
	
	private static long getRequiredLong(HashMap<String, String> values, String key) {
		String value = values.get(key);
		if (value == null || value.trim().isEmpty()) {
			throw new IllegalArgumentException("Missing required value for key '" + key + "'");
		}
		try {
			return Long.parseLong(value.trim());
		} catch (NumberFormatException e) {
			throw new IllegalArgumentException("Invalid long value '" + value + "' for key '" + key + "'", e);
		}
	}

	private static long getLong(HashMap<String, String> values, String string) {
		String value = values.get(string);
		if (value == null) {
			return 0L;
		}
		try {
			return Long.parseLong(value);
		} catch (NumberFormatException e) {
			Timber.w("Invalid long value '%s' for key '%s'", value, string);
			return 0L;
		}
	}

	private static int getInt(HashMap<String, String> values, String string) {
		String value = values.get(string);
		if (value == null) {
			return 0;
		}
		try {
			return Integer.parseInt(value);
		} catch (NumberFormatException e) {
			Timber.w("Invalid int value '%s' for key '%s'", value, string);
			return 0;
		}
	}


	public static Recur createDefaultRecur() {
		Calendar c = Calendar.getInstance();
		NoRecur m = new NoRecur();
		m.startDate = DateUtils.startOfDay(c).getTimeInMillis();
		m.period = RecurPeriod.STOPS_ON_DATE;
		c.add(Calendar.MONTH, 1);
		m.periodParam = DateUtils.endOfDay(c).getTimeInMillis();
		return m;
	}

	public static Period[] periods(Recur recur) {
		RecurInterval interval = recur.interval;
		RecurPeriod period = recur.period;
		if (interval == RecurInterval.NO_RECUR) {
			if (period != RecurPeriod.STOPS_ON_DATE) {
                return new Period[]{PeriodType.THIS_MONTH.calculatePeriod()};
			}
			if (recur.startDate > recur.periodParam) {
				return new Period[0];
			}
			return new Period[]{new Period(PeriodType.CUSTOM, recur.startDate, recur.periodParam)};
		} else {
			return period.repeat(interval, recur.startDate, recur.periodParam);
		}		
	}

}
