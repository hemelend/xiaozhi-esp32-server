import os
import asyncio
from config.config_loader import read_config, get_project_dir, load_config


default_config_file = "config.yaml"
config_file_valid = False


def check_config_file():
    global config_file_valid
    if config_file_valid:
        return
    """
    Simplified configuration check that only informs users about config-file usage.
    """
    custom_config_file = get_project_dir() + "data/." + default_config_file
    if not os.path.exists(custom_config_file):
        raise FileNotFoundError(
            "Configuration file not found: data/.config.yaml. Create the file before starting the server."
        )

    # Check whether configuration is read from the API.
    config = asyncio.run(load_config())
    if config.get("read_config_from_api", False):
        print("Reading configuration from the API.")
        old_config_origin = read_config(custom_config_file)
        if old_config_origin.get("selected_module") is not None:
            error_msg = (
                "Both API-managed and local configurations appear to be enabled.\n"
            )
            error_msg += "\nTo use API-managed configuration:\n"
            error_msg += (
                "1. Copy config_from_api.yaml to the data directory and rename it "
                "to .config.yaml.\n"
            )
            error_msg += (
                "2. Configure the service URLs and credentials as described in "
                "the setup guide.\n"
            )
            raise ValueError(error_msg)
    config_file_valid = True
