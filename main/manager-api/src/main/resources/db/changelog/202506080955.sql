-- The smart console is on.
update `sys_params` set param_value = 'Hello.Xiaozhi;Hello, Jim.;I love you.;How are you?;You're so new.;May;Bruce!;Yoon-soo!;I don't know.;Ice.;Hey, how are you?' where param_code = 'wakeup_words';
update `sys_params` set param_value = 'true' where param_code = 'enable_wakeup_words_response_cache';
