<#import "template.ftl" as layout>
<#import "forms.ftl" as forms>
<@layout.registrationLayout bodyClass="bonde-screen bonde-onboarding" displayInfo=false displayMessage=false; section>

    <#if section = "header">
        ${msg("bondeParticipationTitle")}
    <#elseif section = "description">
        ${msg("bondeParticipationDescription")}
    <#elseif section = "form">
        <form id="kc-profile-form" action="${url.loginAction}" method="post">
            
            <#-- Mensagem global de erro/sucesso -->
            <#-- <#if message?has_content && message.summary?has_content>
                <@forms.alert 
                    type="${message.type!'info'}" 
                    message="${message.summary}" />
            </#if> -->
            
            <@forms.checkboxGroup
                name="themes"
                label=msg("bondeThemes")
                helpText=msg("bondeThemesHelp")
                error=forms.errorMessage(themesError!'')
                required=true
                selectedValues=themes![]
                options=[
                    {"label": msg("bondeOption_clima_meio_ambiente"), "value": "clima_meio_ambiente"},
                    {"label": msg("bondeOption_direitos_indigenas"), "value": "direitos_indigenas"},
                    {"label": msg("bondeOption_territorio_moradia"), "value": "territorio_moradia"},
                    {"label": msg("bondeOption_educacao"), "value": "educacao"},
                    {"label": msg("bondeOption_politica_democracia"), "value": "politica_democracia"},
                    {"label": msg("bondeOption_genero_diversidade"), "value": "genero_diversidade"},
                    {"label": msg("bondeOption_saude_coletiva"), "value": "saude_coletiva"},
                    {"label": msg("bondeOption_seguranca_publica"), "value": "seguranca_publica"},
                    {"label": msg("bondeOption_juventude"), "value": "juventude"},
                    {"label": msg("bondeOption_cultura_arte"), "value": "cultura_arte"},
                    {"label": msg("bondeOption_comunicacao_midia"), "value": "comunicacao_midia"},
                    {"label": msg("bondeOption_trabalho_economia"), "value": "trabalho_economia"}
                ]
            />

            <hr />

            <@forms.radioGroup
                name="participationFrequency"
                label=msg("bondeFrequency")
                helpText=msg("bondeFrequencyHelp")
                error=forms.errorMessage(participationFrequencyError!'')
                required=true
                selectedValue=participationFrequency!''
                options=[
                    {"label": msg("bondeOption_not_involved"), "description": msg("bondeOption_not_involved_description"), "value": "not_involved"},
                    {"label": msg("bondeOption_occasional"), "description": msg("bondeOption_occasional_description"), "value": "occasional"},
                    {"label": msg("bondeOption_engaged"), "description": msg("bondeOption_engaged_description"), "value": "engaged"},
                    {"label": msg("bondeOption_hands_on"), "description": msg("bondeOption_hands_on_description"), "value": "hands_on"}
                ]
            />

            <hr />

            <@forms.checkboxGroup
                name="interests"
                label=msg("bondeParticipationTitle")
                helpText=msg("bondeInterestsHelp")
                error=forms.errorMessage(interestsError!'')
                required=true
                selectedValues=interests![]
                options=[
                    {"label": msg("bondeOption_aprender"), "description": msg("bondeOption_aprender_description"), "value": "aprender"},
                    {"label": msg("bondeOption_agir"), "description": msg("bondeOption_agir_description"), "value": "agir"},
                    {"label": msg("bondeOption_mobilizar"), "description": msg("bondeOption_mobilizar_description"), "value": "mobilizar"}
                ]
            />

            <hr />

            <div class="${properties.kcFormGroupClass!}">
                <label class="${properties.kcLabelClass!}">${msg("bondeTerms")}</label>

                <div class="checkbox-group">
                    <@forms.checkbox
                        name="termsAccepted"
                        label=msg("bondeTermsAccept", "https://bonde-lps-assets.s3.sa-east-1.amazonaws.com/docs/termo_adesao.pdf")
                        required=true
                        value="${(termsAccepted!'off')}"
                        error=forms.errorMessage(termsAcceptedError!'') />

                    <@forms.checkbox
                        name="privacyPolicyAccepted"
                        label=msg("bondePrivacyAccept", "https://bonde-lps-assets.s3.sa-east-1.amazonaws.com/docs/politica_privacidade.pdf")
                        required=true
                        value="${(privacyPolicyAccepted!'off')}"
                        error=forms.errorMessage(privacyPolicyAcceptedError!'') />

                    <@forms.checkbox
                        name="marketingCommsAccepted"
                        label=msg("bondeMarketingAccept")
                        value="${(marketingCommsAccepted!'off')}" />
                </div>
            </div>

            <@forms.continueButtons />
        </form>
    </#if>
</@layout.registrationLayout>