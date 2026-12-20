from datetime import datetime
import cnlunar
from plugins_func.register import register_function, ToolType, ActionResponse, Action

get_lunar_function_desc = {
    "type": "function",
    "function": {
        "name": "get_lunar",
        "description": (
            "Used for lunar-calendar and traditional almanac information for a specific date."
            "The user may specify a query such as lunar date, Heavenly Stems and Earthly Branches, solar terms, zodiac, constellation, BaZi, or auspicious and inauspicious activities."
            "If no query is specified, return the Stem-and-Branch year and lunar date by default."
            "For basic questions such as 'What is today's lunar date?', use the context directly instead of calling this tool."
        ),
        "parameters": {
            "type": "object",
            "properties": {
                "date": {
                    "type": "string",
                    "description": "Date to query in YYYY-MM-DD format, for example 2024-01-01. Uses the current date if omitted.",
                },
                "query": {
                    "type": "string",
                    "description": "Information to query, such as lunar date, Heavenly Stems and Earthly Branches, holidays, solar terms, zodiac, constellation, BaZi, or auspicious activities.",
                },
            },
            "required": [],
        },
    },
}


@register_function("get_lunar", get_lunar_function_desc, ToolType.WAIT)
def get_lunar(date=None, query=None):
    """
    To fetch the current calendar/Agricultural calendars, and information on the calendars such as Tianjian, air-conservation, squalor, constellations, eight words, ecstasy
    """
    from core.utils.cache.manager import cache_manager, CacheType

    # If date parameters are provided, use the specified date; otherwise use the current date
    if date:
        try:
            now = datetime.strptime(date, "%Y-%m-%d")
        except ValueError:
            return ActionResponse(
                Action.REQLLM,
                f"Date format error, please useYYYY-MM-DDFormat, e.g.：2024-01-01",
                None,
            )
    else:
        now = datetime.now()

    current_date = now.strftime("%Y-%m-%d")

    # If query Yes None，Use default text
    if query is None:
        query = "Default query year dry and calendar date"

    # Try to get an agricultural calendar from the cache
    lunar_cache_key = f"lunar_info_{current_date}"
    cached_lunar_info = cache_manager.get(CacheType.LUNAR, lunar_cache_key)
    if cached_lunar_info:
        return ActionResponse(Action.REQLLM, cached_lunar_info, None)

    response_text = f"Respond to user requests for queries based on the following information and provide{query}Relevant information：\n"

    lunar = cnlunar.Lunar(now, godType="8char")
    response_text += (
        "Can not open message：\n"
        "%s年%s%s\n" % (lunar.lunarYearCn, lunar.lunarMonthCn[:-1], lunar.lunarDayCn)
        + "Dry: %s年 %s月 %s日\n" % (lunar.year8Char, lunar.month8Char, lunar.day8Char)
        + "It's not good.: belong%s\n" % (lunar.chineseYearZodiac)
        + "Eight words.: %s\n"
        % (
            " ".join(
                [lunar.year8Char, lunar.month8Char, lunar.day8Char, lunar.twohour8Char]
            )
        )
        + "Today's holiday.: %s\n"
        % (
            ",".join(
                filter(
                    None,
                    (
                        lunar.get_legalHolidays(),
                        lunar.get_otherHolidays(),
                        lunar.get_otherLunarHolidays(),
                    ),
                )
            )
        )
        + "Today's vibrancy.: %s\n" % (lunar.todaySolarTerms)
        + "Next breath.: %s %s年%s月%s日\n"
        % (
            lunar.nextSolarTerm,
            lunar.nextSolarTermYear,
            lunar.nextSolarTermDate[0],
            lunar.nextSolarTermDate[1],
        )
        + "This year's stench.: %s\n"
        % (
            ", ".join(
                [
                    f"{term}({date[0]}月{date[1]}日)"
                    for term, date in lunar.thisYearSolarTermsDic.items()
                ]
            )
        )
        + "You've got to be kidding me.: %s\n" % (lunar.chineseZodiacClash)
        + "Constellation: %s\n" % (lunar.starZodiac)
        + "Naeing.: %s\n" % lunar.get_nayin()
        + "Peng Zhu is a bad man.: %s\n" % (lunar.get_pengTaboo(delimit=", "))
        + "Chile: %sPosition.\n" % lunar.get_today12DayOfficer()[0]
        + "The gods.: %s(%s)\n"
        % (lunar.get_today12DayOfficer()[1], lunar.get_today12DayOfficer()[2])
        + "Twenty-eight.: %s\n" % lunar.get_the28Stars()
        + "Where's Yoshigami?: %s\n" % " ".join(lunar.get_luckyGodsDirection())
        + "Today's birth.: %s\n" % lunar.get_fetalGod()
        + "Yes.: %s\n" % "、".join(lunar.goodThing[:10])
        + "Monopoly.: %s\n" % "、".join(lunar.badThing[:10])
        + "(Default return to dry year and calendar date; return to this day only if it is requested to search for taboo information)"
    )

    # Can not open message
    cache_manager.set(CacheType.LUNAR, lunar_cache_key, response_text)

    return ActionResponse(Action.REQLLM, response_text, None)
