/**
 * This Source Code Form is subject to the terms of the Mozilla Public License,
 * v. 2.0. If a copy of the MPL was not distributed with this file, You can
 * obtain one at http://mozilla.org/MPL/2.0/. OpenMRS is also distributed under
 * the terms of the Healthcare Disclaimer located at http://openmrs.org/license.
 *
 * Copyright (C) OpenMRS Inc. OpenMRS is a registered trademark and the OpenMRS
 * graphic logo is a trademark of OpenMRS Inc.
 */
package org.openmrs.module.reportingrest.web.controller;

import org.apache.commons.lang3.StringUtils;
import org.openmrs.api.context.Context;
import org.openmrs.module.reporting.cohort.definition.CohortDefinition;
import org.openmrs.module.reporting.dataset.DataSet;
import org.openmrs.module.reporting.dataset.definition.DataSetDefinition;
import org.openmrs.module.reporting.definition.DefinitionContext;
import org.openmrs.module.reporting.evaluation.EvaluationContext;
import org.openmrs.module.reporting.evaluation.EvaluationException;
import org.openmrs.module.reporting.evaluation.parameter.Mapped;
import org.openmrs.module.reporting.evaluation.parameter.Parameter;
import org.openmrs.module.reporting.report.Report;
import org.openmrs.module.reporting.report.ReportData;
import org.openmrs.module.reporting.report.ReportRequest;
import org.openmrs.module.reporting.report.definition.ReportDefinition;
import org.openmrs.module.reporting.report.definition.service.ReportDefinitionService;
import org.openmrs.module.reporting.report.renderer.RenderingMode;
import org.openmrs.module.reporting.report.service.ReportService;
import org.openmrs.module.reportingrest.util.ParameterUtil;
import org.openmrs.module.reportingrest.web.ReportFile;
import org.openmrs.module.webservices.rest.SimpleObject;
import org.openmrs.module.webservices.rest.web.ConversionUtil;
import org.openmrs.module.webservices.rest.web.RequestContext;
import org.openmrs.module.webservices.rest.web.RestConstants;
import org.openmrs.module.webservices.rest.web.RestUtil;
import org.openmrs.module.webservices.rest.web.representation.Representation;
import org.openmrs.module.webservices.rest.web.response.GenericRestException;
import org.openmrs.module.webservices.rest.web.response.ObjectNotFoundException;
import org.openmrs.module.webservices.rest.web.v1_0.controller.MainResourceController;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.ResponseStatus;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Controller for {@link CohortDefinition}s
 */
@Controller
@RequestMapping("/rest/" + RestConstants.VERSION_1 + ReportingRestController.REPORTING_REST_NAMESPACE)
public class ReportingRestController extends MainResourceController {

    public static final String REPORTING_REST_NAMESPACE = "/reportingrest";

    /**
     * @see org.openmrs.module.webservices.rest.web.v1_0.controller.BaseRestController#getNamespace()
     */
    @Override
    public String getNamespace() {
        return RestConstants.VERSION_1 + REPORTING_REST_NAMESPACE;
    }

    @RequestMapping(value = "/saveReport", method = RequestMethod.POST)
    @ResponseStatus(HttpStatus.OK)
    public ResponseEntity<String> saveReport(@RequestParam String reportRequestUuid) {
        ReportService reportService = getReportService();
        ReportRequest reportRequest = reportService.getReportRequestByUuid(reportRequestUuid);

        if (!ReportRequest.Status.COMPLETED.equals(reportRequest.getStatus())) {
            return new ResponseEntity<String>("Cannot save report because status is different than completed",
                HttpStatus.BAD_REQUEST);
        }

        Report report = reportService.loadReport(reportRequest);
        reportService.saveReport(report, StringUtils.EMPTY);

        return new ResponseEntity<String>("Report saved successfully", HttpStatus.OK);
    }

    @RequestMapping(value = "/downloadReport", method = RequestMethod.GET)
    @ResponseStatus(HttpStatus.OK)
    public ReportFile downloadReport(@RequestParam String reportRequestUuid) {
        return processAndDownloadReport(reportRequestUuid, getReportService());
    }

    @RequestMapping(value = "/downloadMultipleReports", method = RequestMethod.GET)
    @ResponseStatus(HttpStatus.OK)
    public List<ReportFile> downloadMultipleReports(@RequestParam String reportRequestUuids) {
        List<ReportFile> fileDownloadList = new ArrayList<ReportFile>();
        ReportService reportService = getReportService();
        for (String reportRequestUuid : reportRequestUuids.split(",")) {
            fileDownloadList.add(processAndDownloadReport(reportRequestUuid, reportService));
        }

        return fileDownloadList;
    }

    @RequestMapping(value = "/reportDataSet/{reportDefinitionUuid}/{dataSetKey}", method = RequestMethod.GET)
    @ResponseStatus(HttpStatus.OK)
    @ResponseBody
    public SimpleObject evaluateReportDataSet(HttpServletRequest request,
                                              HttpServletResponse response,
                                              @PathVariable String reportDefinitionUuid,
                                              @PathVariable String dataSetKey) {
        ReportDefinition reportDefinition = DefinitionContext.getReportDefinitionService().getDefinitionByUuid(reportDefinitionUuid);
        if (reportDefinition == null) {
            throw new ObjectNotFoundException("Report definition not found: " +  reportDefinitionUuid);
        }
        Mapped<? extends DataSetDefinition> dataSetDefinition = null;
        for (String key : reportDefinition.getDataSetDefinitions().keySet()) {
            if (key.equals(dataSetKey)) {
                dataSetDefinition = reportDefinition.getDataSetDefinitions().get(key);
            }
        }
        if (dataSetDefinition == null) {
            throw new ObjectNotFoundException("Data set definition not found: " +  dataSetKey);
        }
        EvaluationContext context = new EvaluationContext();
        Map<String, Parameter> unsetParams = new LinkedHashMap<String, Parameter>();
        for (Parameter parameter : reportDefinition.getParameters()) {
            String value = request.getParameter(parameter.getName());
            if (StringUtils.isEmpty(value)) {
                unsetParams.put(parameter.getName(), parameter);
            }
            else {
                Object convertedValue = ConversionUtil.convert(value, parameter.getType());
                context.addParameterValue(parameter.getName(), convertedValue);
            }
        }
        ParameterUtil.addDefaultValues(unsetParams, context);
        for (Parameter parameter : unsetParams.values()) {
            if (parameter.isRequired()) {
                throw new GenericRestException("Parameter " + parameter.getName() + " is required");
            }
        }
        try {
            DataSet dataSet = DefinitionContext.getDataSetDefinitionService().evaluate(dataSetDefinition, context);
            RequestContext requestContext = RestUtil.getRequestContext(request, response, Representation.DEFAULT);
            return (SimpleObject) ConversionUtil.convertToRepresentation(dataSet, requestContext.getRepresentation());
        }
        catch (Exception e) {
            throw new GenericRestException(e);
        }
    }

    @RequestMapping(value = "/runReport/{reportDefinitionUuid}", method = RequestMethod.POST)
    @ResponseBody
    public SimpleObject runReportAsJson(@PathVariable String reportDefinitionUuid,
                                        HttpServletRequest request,
                                        HttpServletResponse response) throws Exception {
        ReportDefinition definition = getDefinitionByUuid(reportDefinitionUuid);
        EvaluationContext evalContext = buildEvaluationContext(definition, request);
        ReportData reportData = evaluateReport(definition, evalContext);
        RequestContext requestContext = RestUtil.getRequestContext(request, response, Representation.DEFAULT);
        return (SimpleObject) ConversionUtil.convertToRepresentation(reportData, requestContext.getRepresentation());
    }

    @RequestMapping(value = "/runReport/{reportDefinitionUuid}/{reportDesignUuid}", method = RequestMethod.POST)
    public void runReportWithDesign(@PathVariable String reportDefinitionUuid,
                                    @PathVariable String reportDesignUuid,
                                    HttpServletRequest request,
                                    HttpServletResponse response) throws Exception {
        ReportDefinition definition = getDefinitionByUuid(reportDefinitionUuid);
        EvaluationContext evalContext = buildEvaluationContext(definition, request);

        RenderingMode renderingMode = null;
        for (RenderingMode mode : getReportService().getRenderingModes(definition)) {
            if (StringUtils.equals(mode.getArgument(), reportDesignUuid)) {
                renderingMode = mode;
                break;
            }
        }
        if (renderingMode == null) {
            throw new IllegalArgumentException("No rendering mode found for report design: " + reportDesignUuid);
        }

        ReportData reportData = evaluateReport(definition, evalContext);

        ReportRequest reportRequest = new ReportRequest();
        reportRequest.setReportDefinition(new Mapped<ReportDefinition>(definition, Collections.<String, Object>emptyMap()));
        reportRequest.setRenderingMode(renderingMode);
        reportRequest.setEvaluateStartDatetime(new Date());

        response.setContentType(renderingMode.getRenderer().getRenderedContentType(reportRequest));
        response.setHeader("Content-Disposition",
                "attachment; filename=\"" + renderingMode.getRenderer().getFilename(reportRequest) + "\"");

        renderingMode.getRenderer().render(reportData, reportDesignUuid, response.getOutputStream());
    }

    private ReportDefinition getDefinitionByUuid(String uuid) {
        ReportDefinition definition = Context.getService(ReportDefinitionService.class).getDefinitionByUuid(uuid);
        if (definition == null) {
            throw new ObjectNotFoundException("ReportDefinition not found: " + uuid);
        }
        return definition;
    }

    private EvaluationContext buildEvaluationContext(ReportDefinition definition, HttpServletRequest request) {
        EvaluationContext evalContext = new EvaluationContext();
        Map<String, Parameter> unsetParams = new LinkedHashMap<String, Parameter>();
        for (Parameter param : definition.getParameters()) {
            String value = request.getParameter(param.getName());
            if (value != null) {
                evalContext.addParameterValue(param.getName(), ConversionUtil.convert(value, param.getType()));
            } else {
                unsetParams.put(param.getName(), param);
            }
        }
        ParameterUtil.addDefaultValues(unsetParams, evalContext);
        for (Parameter param : unsetParams.values()) {
            if (param.isRequired()) {
                throw new IllegalArgumentException("Missing required parameter: " + param.getName());
            }
        }
        return evalContext;
    }

    private ReportData evaluateReport(ReportDefinition definition, EvaluationContext evalContext) {
        try {
            return Context.getService(ReportDefinitionService.class).evaluate(definition, evalContext);
        } catch (EvaluationException e) {
            throw new GenericRestException("Failed to evaluate report: " + e.getMessage(), e);
        }
    }

    private ReportFile processAndDownloadReport(String reportRequestUuid, ReportService reportService) {
        ReportRequest reportRequest = reportService.getReportRequestByUuid(reportRequestUuid);
        if (reportRequest == null) {
            throw new IllegalArgumentException("Report request not found for UUID: " + reportRequestUuid);
        }

        RenderingMode renderingMode = reportRequest.getRenderingMode();
        String fileName = renderingMode.getRenderer().getFilename(reportRequest).replace(" ", "_");
        String contentType = renderingMode.getRenderer().getRenderedContentType(reportRequest);
        byte[] fileContent = reportService.loadRenderedOutput(reportRequest);

        if (fileContent == null) {
            throw new IllegalStateException("Error during loading rendered output");
        } else {
            return new ReportFile(fileName, contentType, fileContent);
        }
    }

    private ReportService getReportService() {
        return Context.getService(ReportService.class);
    }
}
