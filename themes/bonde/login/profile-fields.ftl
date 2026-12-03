<#import "template.ftl" as layout>
<#import "forms.ftl" as forms>
<@layout.registrationLayout bodyClass="bonde-screen bonde-onboarding" displayInfo=false; section>

    <#if section = "header">
        ${msg("bondeProfileTitle")}
    <#elseif section = "description">
        ${msg("bondeProfileDescription")}
    <#elseif section = "form">
        <form id="kc-profile-form" action="${url.loginAction}" method="post">
            
            <#-- Mensagem global de erro/sucesso -->
            <#if message?has_content && message.summary?has_content>
                <@forms.alert 
                    type="${message.type!'info'}" 
                    message="${message.summary}" />
            </#if>
            
            <@forms.inputField
              name="firstName"
              label=msg("bondeFirstName")
              required=true
              placeholder=msg("bondeFirstNamePlaceholder")
              value="${(firstName!'')}"
              error=forms.errorMessage(firstNameError!'') />

            <@forms.inputField
              name="lastName"
              label=msg("bondeLastName")
              required=true
              placeholder=msg("bondeLastNamePlaceholder")
              value="${(lastName!'')}"
              error=forms.errorMessage(lastNameError!'') />

            <@forms.inputField 
                name="birthday"
                label=msg("bondeBirthday")
                type="date"
                placeholder=msg("bondeBirthdayPlaceholder")
                value="${(birthday!'')}"
                error=forms.errorMessage(birthdayError!'') />
            
            <@forms.inputField 
                name="identification"
                label=msg("bondeGender")
                type="select"
                required=true
                placeholder=msg("bondeSelect")
                helpText=msg("bondeGenderHelp")
                value="${(identification!'')}"
                error=forms.errorMessage(identificationError!'')
                options=["cis_woman", "trans_woman", "cis_man", "trans_man", "non_binary", "unsure", "prefer_not"]
                optionLabels={
                    "cis_woman": msg("bondeGender_cis_woman"),
                    "trans_woman": msg("bondeGender_trans_woman"),
                    "cis_man": msg("bondeGender_cis_man"),
                    "trans_man": msg("bondeGender_trans_man"),
                    "non_binary": msg("bondeGender_non_binary"),
                    "unsure": msg("bondeGender_unsure"),
                    "prefer_not": msg("bondeGender_prefer_not")
                } />

            <@forms.inputField
                name="state"
                label=msg("bondeState")
                type="select"
                required=true
                placeholder=msg("bondeSelect")
                value="${(state!'')}"
                error=forms.errorMessage(stateError!'')
                options=["AC","AL","AP","AM","BA","CE","DF","ES","GO","MA","MT","MS","MG","PA","PB","PR","PE","PI","RJ","RN","RS","RO","RR","SC","SP","SE","TO"]
                optionLabels={
                    "AC": "Acre", "AL": "Alagoas", "AP": "Amapá", "AM": "Amazonas",
                    "BA": "Bahia", "CE": "Ceará", "DF": "Distrito Federal", "ES": "Espírito Santo",
                    "GO": "Goiás", "MA": "Maranhão", "MT": "Mato Grosso", "MS": "Mato Grosso do Sul",
                    "MG": "Minas Gerais", "PA": "Pará", "PB": "Paraíba", "PR": "Paraná",
                    "PE": "Pernambuco", "PI": "Piauí", "RJ": "Rio de Janeiro", "RN": "Rio Grande do Norte",
                    "RS": "Rio Grande do Sul", "RO": "Rondônia", "RR": "Roraima", "SC": "Santa Catarina",
                    "SP": "São Paulo", "SE": "Sergipe", "TO": "Tocantins"
                } />
            
            <@forms.inputField 
                name="city"
                label=msg("bondeCity")
                type="text"
                required=true
                placeholder=msg("bondeCityPlaceholder")
                value="${(city!'')}"
                error=forms.errorMessage(cityError!'') />
            
            <div class="checkbox-group">
              <@forms.checkbox 
                  name="allowMemberMessages"
                  label=msg("bondeAllowMessages")
                  value="${(allowMemberMessages!'')}" />
                  
              <@forms.checkbox 
                  name="showProfileDirectory"
                  label=msg("bondeShowProfile")
                  value="${(showProfileDirectory!'')}" />
            </div>
            
            <@forms.continueButtons />
        </form>
        <script src="${url.resourcesPath}/js/cidades.js" defer
                data-loading="${msg("bondeCityLoading")}" data-placeholder="${msg("bondeSelect")}"></script>
    </#if>
</@layout.registrationLayout>