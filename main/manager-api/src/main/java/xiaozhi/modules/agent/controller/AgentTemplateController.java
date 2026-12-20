package xiaozhi.modules.agent.controller;

import java.util.List;
import java.util.Map;

import org.apache.shiro.authz.annotation.RequiresPermissions;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import xiaozhi.common.constant.Constant;
import xiaozhi.common.page.PageData;
import xiaozhi.common.utils.ConvertUtils;
import xiaozhi.common.utils.Result;
import xiaozhi.common.utils.ResultUtils;
import xiaozhi.modules.agent.entity.AgentTemplateEntity;
import xiaozhi.modules.agent.service.AgentTemplateService;
import xiaozhi.modules.agent.vo.AgentTemplateVO;

@Tag(name = "AgentTemplateManagement")
@AllArgsConstructor
@RestController
@RequestMapping("/agent/template")
public class AgentTemplateController {

    private final AgentTemplateService agentTemplateService;

    // Alone. normal Permissions(Not Classes superAdmin)It's intentional.:
    // Normal users also need to query available templates,with /page Management entrance separation,Maintenance of the original contract of conduct.
    @GetMapping
    @Operation(summary = "AgentTemplatelist")
    @RequiresPermissions("sys:role:normal")
    public Result<List<AgentTemplateEntity>> getAgentTemplates() {
        List<AgentTemplateEntity> list = agentTemplateService
                .list(new QueryWrapper<AgentTemplateEntity>().orderByAsc("sort"));
        return new Result<List<AgentTemplateEntity>>().ok(list);
    }

    @GetMapping("/page")
    @Operation(summary = "GetTemplatePagelist")
    @RequiresPermissions("sys:role:superAdmin")
    @Parameters({
            @Parameter(name = Constant.PAGE, description = "CurrentPage numberfrom1Start", required = true),
            @Parameter(name = Constant.LIMIT, description = "Per pageShowRecordcount", required = true),
            @Parameter(name = "agentname", description = "Template nameBlurQuery")
    })
    public Result<PageData<AgentTemplateVO>> getAgentTemplatesPage(
            @Parameter(hidden = true) @RequestParam Map<String, Object> params) {

        // Create Page Break Object
        int page = Integer.parseInt(params.getOrDefault(Constant.PAGE, "1").toString());
        int limit = Integer.parseInt(params.getOrDefault(Constant.LIMIT, "10").toString());
        Page<AgentTemplateEntity> pageInfo = new Page<>(page, limit);

        // Create Query Conditions
        QueryWrapper<AgentTemplateEntity> wrapper = new QueryWrapper<>();
        String agentName = (String) params.get("agentname");
        if (agentName != null && !agentName.isEmpty()) {
            wrapper.like("agent_name", agentName);
        }
        wrapper.orderByAsc("sort");

        // Execute page break queries
        IPage<AgentTemplateEntity> pageResult = agentTemplateService.page(pageInfo, wrapper);

        // UseConvertUtilsConvert toVOList
        List<AgentTemplateVO> voList = ConvertUtils.sourceToTarget(pageResult.getRecords(), AgentTemplateVO.class);

        // Rehabilitation:Create with Constructive FunctionsPageDataObject,Not unincorporated.+setter
        PageData<AgentTemplateVO> pageData = new PageData<>(voList, pageResult.getTotal());

        return new Result<PageData<AgentTemplateVO>>().ok(pageData);
    }

    @GetMapping("/{id}")
    @Operation(summary = "GetTemplateDetails")
    @RequiresPermissions("sys:role:superAdmin")
    public Result<AgentTemplateVO> getAgentTemplateById(@PathVariable("id") String id) {
        AgentTemplateEntity template = agentTemplateService.getById(id);
        if (template == null) {
            return ResultUtils.error("Template does not exist");
        }

        // UseConvertUtilsConvert toVO
        AgentTemplateVO vo = ConvertUtils.sourceToTarget(template, AgentTemplateVO.class);

        return ResultUtils.success(vo);
    }

    @PostMapping
    @Operation(summary = "CreateTemplate")
    @RequiresPermissions("sys:role:superAdmin")
    public Result<AgentTemplateEntity> createAgentTemplate(@Valid @RequestBody AgentTemplateEntity template) {
        // Sets the sorting value as the next available serial number
        template.setSort(agentTemplateService.getNextAvailableSort());

        boolean saved = agentTemplateService.save(template);
        if (saved) {
            return ResultUtils.success(template);
        } else {
            return ResultUtils.error("CreateTemplateFailed");
        }
    }

    @PutMapping
    @Operation(summary = "UpdateTemplate")
    @RequiresPermissions("sys:role:superAdmin")
    public Result<AgentTemplateEntity> updateAgentTemplate(@Valid @RequestBody AgentTemplateEntity template) {
        boolean updated = agentTemplateService.updateById(template);
        if (updated) {
            return ResultUtils.success(template);
        } else {
            return ResultUtils.error("UpdateTemplateFailed");
        }
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "DeleteTemplate")
    @RequiresPermissions("sys:role:superAdmin")
    public Result<String> deleteAgentTemplate(@PathVariable("id") String id) {
        // Ask for template information to delete first,Get its sorting value
        AgentTemplateEntity template = agentTemplateService.getById(id);
        if (template == null) {
            return ResultUtils.error("Template does not exist");
        }

        Integer deletedSort = template.getSort();

        // Execute Delete Operation
        boolean deleted = agentTemplateService.removeById(id);
        if (deleted) {
            // After Successful Delete,Reorder the remaining templates
            agentTemplateService.reorderTemplatesAfterDelete(deletedSort);
            return ResultUtils.success("DeleteTemplateSuccess");
        } else {
            return ResultUtils.error("DeleteTemplateFailed");
        }
    }


    // Add a new batch deletion method,Use DifferentURL
    @PostMapping("/batch-remove")
    @Operation(summary = "Batch deleteTemplate")
    @RequiresPermissions("sys:role:superAdmin")
    public Result<String> batchRemoveAgentTemplates(@RequestBody List<String> ids) {
        boolean deleted = agentTemplateService.removeByIds(ids);
        if (deleted) {
            return ResultUtils.success("BatchDeleted successfully");
        } else {
            return ResultUtils.error("Batch deleteTemplateFailed");
        }
    }
}
