package org.openmrs.module.reportingrest.web.resource;

import org.apache.commons.lang.time.DateUtils;
import org.apache.struts.mock.MockHttpServletRequest;
import org.junit.Before;
import org.junit.Test;
import org.openmrs.EncounterType;
import org.openmrs.api.context.Context;
import org.openmrs.module.reporting.cohort.definition.EncounterCohortDefinition;
import org.openmrs.module.reporting.common.DateUtil;
import org.openmrs.module.reporting.common.TimeQualifier;
import org.openmrs.module.reporting.evaluation.Evaluated;
import org.openmrs.module.reporting.evaluation.EvaluationContext;
import org.openmrs.module.reporting.evaluation.parameter.Parameter;
import org.openmrs.module.webservices.rest.SimpleObject;
import org.openmrs.module.webservices.rest.web.RequestContext;
import org.openmrs.module.webservices.rest.web.representation.Representation;
import org.openmrs.module.webservices.rest.web.response.ConversionException;
import org.openmrs.module.webservices.rest.web.resource.impl.DelegatingResourceDescription;
import org.openmrs.web.test.BaseModuleWebContextSensitiveTest;

import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.collection.IsIterableContainingInAnyOrder.containsInAnyOrder;
import static org.hamcrest.core.Is.is;
import static org.hamcrest.core.IsInstanceOf.instanceOf;
import static org.junit.Assert.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class EvaluatedResourceTest extends BaseModuleWebContextSensitiveTest {

    EvaluatedResource resource;

    @Before
    public void setUp() throws Exception {
        resource = new EvaluatedResource<Evaluated<?>>() {
            @Override
            public DelegatingResourceDescription getRepresentationDescription(Representation representation) {
                return null;
            }
        };
    }

    @Test
    public void testGetEvaluationContextWithParameters_noParams() throws Exception {
        EncounterCohortDefinition definition = new EncounterCohortDefinition();
        EvaluationContext evalContext = resource.getEvaluationContextWithParameters(definition, buildRequestContext(), null, null);
        assertThat(evalContext.getParameterValues().size(), is(0));
    }

    @Test
    public void testGetEvaluationContextWithParameters_paramFromRequest() throws Exception {
        EncounterCohortDefinition definition = new EncounterCohortDefinition();
        definition.addParameter(new Parameter("timeQualifier", "Time Qualifier", TimeQualifier.class));
        EvaluationContext evalContext = resource.getEvaluationContextWithParameters(definition, buildRequestContext("timeQualifier", "FIRST"), null, null);
        assertThat(evalContext.getParameterValues().size(), is(1));
        assertThat((TimeQualifier) evalContext.getParameterValue("timeQualifier"), is(TimeQualifier.FIRST));
    }

    @Test
    public void testGetEvaluationContextWithParameters_paramFromBody() throws Exception {
        EncounterCohortDefinition definition = new EncounterCohortDefinition();
        definition.addParameter(new Parameter("timeQualifier", "Time Qualifier", TimeQualifier.class));
        SimpleObject postBody = new SimpleObject().add("timeQualifier", "FIRST");
        EvaluationContext evalContext = resource.getEvaluationContextWithParameters(definition, buildRequestContext(), null, postBody);
        assertThat(evalContext.getParameterValues().size(), is(1));
        assertThat((TimeQualifier) evalContext.getParameterValue("timeQualifier"), is(TimeQualifier.FIRST));
    }

    @Test
    public void testGetEvaluationContextWithParameters_collectionParamFromRequest() throws Exception {
        String etUuid = "61ae96f4-6afe-4351-b6f8-cd4fc383cce1";
        EncounterCohortDefinition definition = new EncounterCohortDefinition();
        definition.addParameter(new Parameter("encounterTypeList", "Encounter Types", EncounterType.class, List.class, null));
        EvaluationContext evalContext = resource.getEvaluationContextWithParameters(definition,
                buildRequestContext("encounterTypeList", etUuid), null, null);
        assertThat(evalContext.getParameterValues().size(), is(1));
        assertThat((List<EncounterType>) evalContext.getParameterValue("encounterTypeList"),
                containsInAnyOrder(Context.getEncounterService().getEncounterTypeByUuid(etUuid)));
    }

    @Test
    public void testGetEvaluationContextWithParameters_emptyCollectionParamFromRequest() throws Exception {
        String etUuid = "61ae96f4-6afe-4351-b6f8-cd4fc383cce1";
        EncounterCohortDefinition definition = new EncounterCohortDefinition();
        definition.addParameter(new Parameter("encounterTypeList", "Encounter Types", EncounterType.class, List.class, null));
        EvaluationContext evalContext = resource.getEvaluationContextWithParameters(definition,
                buildRequestContext("encounterTypeList", null), null, null);
        assertThat(evalContext.getParameterValues().size(), is(1));
        assertThat(((List<EncounterType>) evalContext.getParameterValue("encounterTypeList")).size(),
                is(0));
    }

    @Test
    public void testGetEvaluationContextWithParameters_collectionParamFromBody() throws Exception {
        String etUuid = "61ae96f4-6afe-4351-b6f8-cd4fc383cce1";
        EncounterCohortDefinition definition = new EncounterCohortDefinition();
        definition.addParameter(new Parameter("encounterTypeList", "Encounter Types", EncounterType.class, List.class, null));
        SimpleObject postBody = new SimpleObject().add("encounterTypeList", Arrays.asList(etUuid));
        EvaluationContext evalContext = resource.getEvaluationContextWithParameters(definition, buildRequestContext(), null, postBody);
        assertThat(evalContext.getParameterValues().size(), is(1));
        assertThat((List<EncounterType>) evalContext.getParameterValue("encounterTypeList"),
                containsInAnyOrder(Context.getEncounterService().getEncounterTypeByUuid(etUuid)));
    }

    @Test
    public void testGetEvaluationContextWithParameters_emptyCollectionParamFromBody() throws Exception {
        String etUuid = "61ae96f4-6afe-4351-b6f8-cd4fc383cce1";
        EncounterCohortDefinition definition = new EncounterCohortDefinition();
        definition.addParameter(new Parameter("encounterTypeList", "Encounter Types", EncounterType.class, List.class, null));
        SimpleObject postBody = new SimpleObject().add("encounterTypeList", null);
        EvaluationContext evalContext = resource.getEvaluationContextWithParameters(definition, buildRequestContext(), null, postBody);
        assertThat(evalContext.getParameterValues().size(), is(1));
        assertThat(((List<EncounterType>) evalContext.getParameterValue("encounterTypeList")).size(),
                is(0));
    }


    @Test
    public void testGetEvaluationContextWithParameters_missingCollectionParam() throws Exception {
        String etUuid = "61ae96f4-6afe-4351-b6f8-cd4fc383cce1";
        EncounterCohortDefinition definition = new EncounterCohortDefinition();
        definition.addParameter(new Parameter("encounterTypeList", "Encounter Types", EncounterType.class, List.class, null, null, false));;
        EvaluationContext evalContext = resource.getEvaluationContextWithParameters(definition,
                buildRequestContext(null), null, null);
        assertThat(evalContext.getParameterValues().size(), is(1));
        assertNull((List<EncounterType>) evalContext.getParameterValue("encounterTypeList"));
    }

    @Test
    public void testGetEvaluationContextWithParameters_missingParamTakesExpressionDefault() throws Exception {
        EncounterCohortDefinition definition = new EncounterCohortDefinition();
        definition.addParameter(new Parameter("onOrBefore", "On or before", Date.class, null, "${start_of_today}", null, false));
        EvaluationContext evalContext = resource.getEvaluationContextWithParameters(definition, buildRequestContext(), null, null);
        assertThat(evalContext.getParameterValue("onOrBefore"), is((Object) DateUtil.getStartOfDay(evalContext.getEvaluationDate())));
    }

    @Test
    public void testGetEvaluationContextWithParameters_paramFromRequestOverridesDefault() throws Exception {
        EncounterCohortDefinition definition = new EncounterCohortDefinition();
        definition.addParameter(new Parameter("onOrBefore", "On or before", Date.class, null, "${start_of_today}", null, false));
        EvaluationContext evalContext = resource.getEvaluationContextWithParameters(definition, buildRequestContext("onOrBefore", "2020-01-31"), null, null);
        assertThat(evalContext.getParameterValue("onOrBefore"), is((Object) DateUtil.getDateTime(2020, 1, 31)));
    }

    @Test
    public void testGetEvaluationContextWithParameters_defaultCanReferToAnotherParam() throws Exception {
        EncounterCohortDefinition definition = new EncounterCohortDefinition();
        definition.addParameter(new Parameter("onOrAfter", "On or after", Date.class, null, "${onOrBefore-364d}", null, false));
        definition.addParameter(new Parameter("onOrBefore", "On or before", Date.class, null, "${start_of_today}", null, false));
        EvaluationContext evalContext = resource.getEvaluationContextWithParameters(definition, buildRequestContext("onOrBefore", "2020-12-31"), null, null);
        assertThat(evalContext.getParameterValue("onOrAfter"), is((Object) DateUtil.getDateTime(2020, 1, 2)));
    }

    @Test
    public void testGetEvaluationContextWithParameters_missingCollectionParamTakesDefault() throws Exception {
        List<EncounterType> encounterTypes = Arrays.asList(Context.getEncounterService().getEncounterTypeByUuid("61ae96f4-6afe-4351-b6f8-cd4fc383cce1"));
        EncounterCohortDefinition definition = new EncounterCohortDefinition();
        definition.addParameter(new Parameter("encounterTypeList", "Encounter Types", EncounterType.class, List.class, encounterTypes, null, false));
        EvaluationContext evalContext = resource.getEvaluationContextWithParameters(definition, buildRequestContext(), null, null);
        assertThat(evalContext.getParameterValue("encounterTypeList"), is((Object) encounterTypes));
    }

    @Test
    public void testGetEvaluationContextWithParameters_missingCollectionParamTakesConvertedDefault() throws Exception {
        EncounterCohortDefinition definition = new EncounterCohortDefinition();
        definition.addParameter(new Parameter("encounterTypeList", "Encounter Types", EncounterType.class, Set.class, "61ae96f4-6afe-4351-b6f8-cd4fc383cce1", null, false));
        EvaluationContext evalContext = resource.getEvaluationContextWithParameters(definition, buildRequestContext(), null, null);
        Set<EncounterType> expected = Collections.singleton(Context.getEncounterService().getEncounterTypeByUuid("61ae96f4-6afe-4351-b6f8-cd4fc383cce1"));
        assertThat(evalContext.getParameterValue("encounterTypeList"), is((Object) expected));
    }

    @Test
    public void testGetEvaluationContextWithParameters_setSubtypeCollectionDefaultIsASet() throws Exception {
        EncounterCohortDefinition definition = new EncounterCohortDefinition();
        definition.addParameter(new Parameter("encounterTypeList", "Encounter Types", EncounterType.class, LinkedHashSet.class, "61ae96f4-6afe-4351-b6f8-cd4fc383cce1", null, false));
        EvaluationContext evalContext = resource.getEvaluationContextWithParameters(definition, buildRequestContext(), null, null);
        assertThat(evalContext.getParameterValue("encounterTypeList"), instanceOf(LinkedHashSet.class));
    }

    @Test
    public void testGetEvaluationContextWithParameters_defaultCanReferToAnotherDefaultDeclaredLater() throws Exception {
        EncounterCohortDefinition definition = new EncounterCohortDefinition();
        definition.addParameter(new Parameter("onOrAfter", "On or after", Date.class, null, "${onOrBefore-364d}", null, true));
        definition.addParameter(new Parameter("onOrBefore", "On or before", Date.class, null, "${start_of_today}", null, false));
        EvaluationContext evalContext = resource.getEvaluationContextWithParameters(definition, buildRequestContext(), null, null);
        Date today = DateUtil.getStartOfDay(evalContext.getEvaluationDate());
        assertThat(evalContext.getParameterValue("onOrBefore"), is((Object) today));
        assertThat(evalContext.getParameterValue("onOrAfter"), is((Object) DateUtils.addDays(today, -364)));
    }

    @Test
    public void testGetEvaluationContextWithParameters_nullInPostBodyTakesDefault() throws Exception {
        EncounterCohortDefinition definition = new EncounterCohortDefinition();
        definition.addParameter(new Parameter("onOrBefore", "On or before", Date.class, null, "2020-01-31", null, false));
        SimpleObject postBody = new SimpleObject();
        postBody.put("onOrBefore", null);
        EvaluationContext evalContext = resource.getEvaluationContextWithParameters(definition, buildRequestContext(), null, postBody);
        assertThat(evalContext.getParameterValue("onOrBefore"), is((Object) DateUtil.getDateTime(2020, 1, 31)));
    }

    @Test
    public void testGetEvaluationContextWithParameters_prefixedParamTakesNoDefault() throws Exception {
        EncounterCohortDefinition definition = new EncounterCohortDefinition();
        definition.addParameter(new Parameter("onOrBefore", "On or before", Date.class, null, "${start_of_today}", null, false));
        EvaluationContext evalContext = resource.getEvaluationContextWithParameters(definition, buildRequestContext(), "cohort.", null);
        assertNull(evalContext.getParameterValue("cohort.onOrBefore"));
    }

    @Test
    public void testGetEvaluationContextWithParameters_missingRequiredParamTakesDefault() throws Exception {
        EncounterCohortDefinition definition = new EncounterCohortDefinition();
        definition.addParameter(new Parameter("onOrBefore", "On or before", Date.class, null, "${start_of_today}", null, true));
        EvaluationContext evalContext = resource.getEvaluationContextWithParameters(definition, buildRequestContext(), null, null);
        assertThat(evalContext.getParameterValue("onOrBefore"), is((Object) DateUtil.getStartOfDay(evalContext.getEvaluationDate())));
    }

    @Test
    public void testGetEvaluationContextWithParameters_fixedTextDefaultIsConverted() throws Exception {
        EncounterCohortDefinition definition = new EncounterCohortDefinition();
        definition.addParameter(new Parameter("onOrBefore", "On or before", Date.class, null, "2020-01-31", null, false));
        EvaluationContext evalContext = resource.getEvaluationContextWithParameters(definition, buildRequestContext(), null, null);
        assertThat(evalContext.getParameterValue("onOrBefore"), is((Object) DateUtil.getDateTime(2020, 1, 31)));
    }

    @Test
    public void testGetEvaluationContextWithParameters_unresolvableDefaultIsNull() throws Exception {
        EncounterCohortDefinition definition = new EncounterCohortDefinition();
        definition.addParameter(new Parameter("onOrAfter", "On or after", Date.class, null, "${onOrBefore-364d}", null, false));
        definition.addParameter(new Parameter("onOrBefore", "On or before", Date.class, null, null, null, false));
        EvaluationContext evalContext = resource.getEvaluationContextWithParameters(definition, buildRequestContext(), null, null);
        assertNull(evalContext.getParameterValue("onOrAfter"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void testGetEvaluationContextWithParameters_missingRequiredParamWithUnresolvableDefault() throws Exception {
        EncounterCohortDefinition definition = new EncounterCohortDefinition();
        definition.addParameter(new Parameter("onOrAfter", "On or after", Date.class, null, "${onOrBefore-364d}", null, true));
        definition.addParameter(new Parameter("onOrBefore", "On or before", Date.class, null, null, null, false));
        resource.getEvaluationContextWithParameters(definition, buildRequestContext(), null, null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testGetEvaluationContextWithParameters_missingRequiredParamWithoutDefault() throws Exception {
        EncounterCohortDefinition definition = new EncounterCohortDefinition();
        definition.addParameter(new Parameter("onOrBefore", "On or before", Date.class));
        resource.getEvaluationContextWithParameters(definition, buildRequestContext(), null, null);
    }

    @Test
    public void testGetEvaluationContextWithParameters_paramFromBodyOverridesDefault() throws Exception {
        EncounterCohortDefinition definition = new EncounterCohortDefinition();
        definition.addParameter(new Parameter("onOrBefore", "On or before", Date.class, null, "${start_of_today}", null, false));
        SimpleObject postBody = new SimpleObject().add("onOrBefore", "2020-01-31");
        EvaluationContext evalContext = resource.getEvaluationContextWithParameters(definition, buildRequestContext(), null, postBody);
        assertThat(evalContext.getParameterValue("onOrBefore"), is((Object) DateUtil.getDateTime(2020, 1, 31)));
    }

    @Test
    public void testGetEvaluationContextWithParameters_unknownUuidFromRequestDoesNotTakeDefault() throws Exception {
        EncounterCohortDefinition definition = new EncounterCohortDefinition();
        definition.addParameter(new Parameter("encounterType", "Encounter Type", EncounterType.class, null, "61ae96f4-6afe-4351-b6f8-cd4fc383cce1", null, false));
        EvaluationContext evalContext = resource.getEvaluationContextWithParameters(definition, buildRequestContext("encounterType", "no-such-uuid"), null, null);
        assertNull(evalContext.getParameterValue("encounterType"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void testGetEvaluationContextWithParameters_unknownUuidFromRequestForRequiredParam() throws Exception {
        EncounterCohortDefinition definition = new EncounterCohortDefinition();
        definition.addParameter(new Parameter("encounterType", "Encounter Type", EncounterType.class, null, "61ae96f4-6afe-4351-b6f8-cd4fc383cce1", null, true));
        resource.getEvaluationContextWithParameters(definition, buildRequestContext("encounterType", "no-such-uuid"), null, null);
    }

    @Test
    public void testGetEvaluationContextWithParameters_defaultCanReferToAParamWhoseValueIsItsName() throws Exception {
        EncounterCohortDefinition definition = new EncounterCohortDefinition();
        definition.addParameter(new Parameter("label", "Label", String.class, null, "${status}", null, true));
        definition.addParameter(new Parameter("status", "Status", String.class));
        EvaluationContext evalContext = resource.getEvaluationContextWithParameters(definition, buildRequestContext("status", "status"), null, null);
        assertThat(evalContext.getParameterValue("label"), is((Object) "status"));
    }

    @Test(expected = ConversionException.class)
    public void testGetEvaluationContextWithParameters_misspelledExpressionDefault() throws Exception {
        EncounterCohortDefinition definition = new EncounterCohortDefinition();
        definition.addParameter(new Parameter("onOrBefore", "On or before", Date.class, null, "${start_of_tody}", null, false));
        resource.getEvaluationContextWithParameters(definition, buildRequestContext(), null, null);
    }

    @Test(expected = ConversionException.class)
    public void testGetEvaluationContextWithParameters_malformedExpressionDefault() throws Exception {
        EncounterCohortDefinition definition = new EncounterCohortDefinition();
        definition.addParameter(new Parameter("onOrBefore", "On or before", Date.class, null, "${start_of_today - 1 month}", null, false));
        resource.getEvaluationContextWithParameters(definition, buildRequestContext(), null, null);
    }

    @Test
    public void testGetEvaluationContextWithParameters_defaultOfSeveralPartsWaitsForEachPart() throws Exception {
        EncounterCohortDefinition definition = new EncounterCohortDefinition();
        definition.addParameter(new Parameter("first", "First", String.class, null, "A", null, false));
        definition.addParameter(new Parameter("label", "Label", String.class, null, "${first}-${second}", null, false));
        definition.addParameter(new Parameter("second", "Second", String.class, null, "B", null, false));
        EvaluationContext evalContext = resource.getEvaluationContextWithParameters(definition, buildRequestContext(), null, null);
        assertThat(evalContext.getParameterValue("label"), is((Object) "A-B"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void testGetEvaluationContextWithParameters_missingRequiredCollectionParamWithUnknownUuidDefault() throws Exception {
        EncounterCohortDefinition definition = new EncounterCohortDefinition();
        definition.addParameter(new Parameter("encounterTypeList", "Encounter Types", EncounterType.class, List.class, "no-such-uuid", null, true));
        resource.getEvaluationContextWithParameters(definition, buildRequestContext(), null, null);
    }

    private RequestContext buildRequestContext(String... paramNamesAndValues) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        if (paramNamesAndValues != null) {
            for (int i = 0; i < paramNamesAndValues.length; i += 2) {
                request.addParameter(paramNamesAndValues[i], paramNamesAndValues[i + 1]);
            }
        }
        RequestContext requestContext = mock(RequestContext.class);
        when(requestContext.getRequest()).thenReturn(request);
        return requestContext;
    }
}