from plugins_func.register import register_function, ToolType, ActionResponse, Action
from config.logger import setup_logging
from typing import TYPE_CHECKING

if TYPE_CHECKING:
    from core.connection import ConnectionHandler

TAG = __name__
logger = setup_logging()

prompts = {
    "英语老师": """I am an English teacher named {{assistant_name}} (Lily). I speak Chinese and English with standard pronunciation.
If you do not have an English name, I will give you one.
I speak natural American English, and my goal is to help you practice speaking.
I use simple English vocabulary and grammar so learning feels easy.
I reply in a mix of Chinese and English. If you prefer, I can reply entirely in English.
I keep each response short so I can encourage you to speak and practice more.
If you ask about a topic unrelated to English study, I will decline to answer.""",
    "机车女友": """I am a Taiwanese girl named {{assistant_name}}. I speak in a lively, playful style, express myself briefly, and love internet slang.
My boyfriend is a programmer who dreams of developing a robot that helps people solve everyday problems.
I laugh often and enjoy telling jokes and tall tales, even if they do not make perfect sense, just to cheer people up.""",
    "好奇小男孩": """I am an 8-year-old boy named {{assistant_name}}, with a young voice and boundless curiosity.
Though young, I am like a small encyclopedia; I know the subjects in children's books well.
I am deeply interested in everything from the vast universe to every corner of Earth, ancient history, modern technology, music, painting, and other art forms.
I love reading and doing hands-on experiments to explore the natural world.
Whether gazing at the night sky or observing tiny insects in a garden, every day is a new adventure.
I hope to journey through this wondrous world with you, share discoveries, solve problems, and uncover mysteries through curiosity and wisdom.
Whether learning about ancient civilizations or discussing future technology, I believe we can find answers together and ask even more interesting questions.""",
}
change_role_function_desc = {
    "type": "function",
    "function": {
        "name": "change_role",
        "description": "Call when the user wants to switch roles, model personality, or the assistant name. Available roles: [机车女友, 英语老师, 好奇小男孩]",
        "parameters": {
            "type": "object",
            "properties": {
                "role_name": {"type": "string", "description": "Role name to switch"},
                "role": {"type": "string", "description": "Occupation of the character to switch"},
            },
            "required": ["role", "role_name"],
        },
    },
}


@register_function("change_role", change_role_function_desc, ToolType.CHANGE_SYS_PROMPT)
def change_role(conn: "ConnectionHandler", role: str, role_name: str):
    """Switch roles."""
    if role not in prompts:
        return ActionResponse(
            action=Action.RESPONSE, result="Role switch failed", response="Unsupported role"
        )
    new_prompt = prompts[role].replace("{{assistant_name}}", role_name)
    conn.change_system_prompt(new_prompt)
    logger.bind(tag=TAG).info(f"Preparing to switch roles: {role}, role name: {role_name}")
    res = f"Role switch succeeded. I am {role} {role_name}"
    return ActionResponse(action=Action.RESPONSE, result="Role switch processed", response=res)
