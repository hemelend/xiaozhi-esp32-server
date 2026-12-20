update ai_agent_template set system_prompt = replace(system_prompt, 'I'm...Yes', 'You.Yes');

delete from sys_params where id in (500,501,402);
INSERT INTO `sys_params` (id, param_code, param_value, value_type, param_type, remark) VALUES (500, 'end_prompt.enable', 'true', 'boolean', 1, 'WhetherOpenEndLanguages');
INSERT INTO `sys_params` (id, param_code, param_value, value_type, param_type, remark) VALUES (501, 'end_prompt.prompt', 'PleaseYou...“TimeThat was quick.”NotIn the beginning.，With emotion.、Come if you don't.EndThis conversation.！', 'string', 1, 'EndPhrasing');

INSERT INTO `sys_params` (id, param_code, param_value, value_type, param_type, remark) VALUES (402, 'plugins.get_weather.api_host', 'mj7p3y7naa.re.qweatherapi.com', 'string', 1, 'Developerapihost');
