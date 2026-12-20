from config.logger import setup_logging
from enum import Enum

TAG = __name__

logger = setup_logging()


class ToolType(Enum):
    NONE = (1, "No other operation after calling the tool")
    WAIT = (2, "Call tool, wait for function to return")
    CHANGE_SYS_PROMPT = (3, "Update the system prompt, persona, or role")
    SYSTEM_CTL = (
        4,
        "System controls such as exiting or playing music; requires connection parameters",
    )
    IOT_CTL = (5, "IoT device control; requires connection parameters")
    MCP_CLIENT = (6, "MCPClient")

    def __init__(self, code, message):
        self.code = code
        self.message = message


class Action(Enum):
    ERROR = (-1, "Error")
    NOTFOUND = (0, "No function found")
    NONE = (1, "No further action")
    RESPONSE = (2, "Respond directly")
    REQLLM = (3, "Generate a response with the LLM after calling the function")
    RECORD = (4, "Record the tool call in the conversation without calling the LLM")

    def __init__(self, code, message):
        self.code = code
        self.message = message


class ActionResponse:
    def __init__(self, action: Action, result=None, response=None):
        self.action = action  # Action Type
        self.result = result  # Result of action
        self.response = response  # Contents of the direct response


class FunctionItem:
    def __init__(self, name, description, func, type):
        self.name = name
        self.description = description
        self.func = func
        self.type = type


class DeviceTypeRegistry:
    """Equipment type registration form for managementIOTDevice Type and its Functions"""

    def __init__(self):
        self.type_functions = {}  # type_signature -> {func_name: FunctionItem}

    def generate_device_type_id(self, descriptor):
        """Type of generation by equipment capability descriptionID"""
        properties = sorted(descriptor["properties"].keys())
        methods = sorted(descriptor["methods"].keys())
        # Use combinations of properties and methods as the only identifier for equipment type
        type_signature = (
            f"{descriptor['name']}:{','.join(properties)}:{','.join(methods)}"
        )
        return type_signature

    def get_device_functions(self, type_id):
        """Get All Functions for Device Type"""
        return self.type_functions.get(type_id, {})

    def register_device_type(self, type_id, functions):
        """Type of registered device and its function"""
        if type_id not in self.type_functions:
            self.type_functions[type_id] = functions


# Register Dictionary for Initialization Functions
all_function_registry = {}
# Module Name -> Map of the list of function names to expand the module level plugin to a specific function First Name
module_func_map = {}


def register_function(name, desc, type=None):
    """Decorator for the registration function to the registration dictionary

    Synchronous functions run in a worker thread and cannot call async APIs from the
    event loop. Functions that use await (for example, httpx calls) must be declared
    with async def.
    """

    def decorator(func):
        all_function_registry[name] = FunctionItem(name, desc, func, type)
        # Records the map of the module name to the function name for expand Module Level Plugin Configuration
        module_name = func.__module__.split(".")[-1]
        module_func_map.setdefault(module_name, []).append(name)
        logger.bind(tag=TAG).debug(f"Function '{name}' Loaded to register for use")
        return func

    return decorator


def register_device_function(name, desc, type=None):
    """Decorator for the registration device level to the registration dictionary"""

    def decorator(func):
        logger.bind(tag=TAG).debug(f"Device Functions '{name}' Loaded")
        return func

    return decorator


class FunctionRegistry:
    def __init__(self):
        self.function_registry = {}
        self.logger = setup_logging()

    def register_function(self, name, func_item=None):
        # Register func_item directly when provided.
        if func_item:
            self.function_registry[name] = func_item
            self.logger.bind(tag=TAG).debug(f"Function '{name}' Direct registration successful")
            return func_item

        # Otherwise fromall_function_registryOrganisation
        func = all_function_registry.get(name)
        if not func:
            self.logger.bind(tag=TAG).error(f"Function '{name}' Not found")
            return None
        self.function_registry[name] = func
        self.logger.bind(tag=TAG).debug(f"Function '{name}' Registered successfully")
        return func

    def unregister_function(self, name):
        # Cancel function, check if it exists
        if name not in self.function_registry:
            self.logger.bind(tag=TAG).error(f"Function '{name}' Not found")
            return False
        self.function_registry.pop(name, None)
        self.logger.bind(tag=TAG).info(f"Function '{name}' Logout successful")
        return True

    def get_function(self, name):
        return self.function_registry.get(name)

    def get_all_functions(self):
        return self.function_registry

    def get_all_function_desc(self):
        return [func.description for _, func in self.function_registry.items()]
