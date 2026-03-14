pipeline {
    agent { label 'windows' }

    parameters {
        choice(name: 'SUITE', choices: ['testng.xml', 'testng-smoke.xml', 'testng-regression.xml'], description: 'Select a TestNG suite file to run')
        string(name: 'EXTRA_ARGS', defaultValue: '', description: 'Additional Maven args (e.g., -Denv=uat -Dbrowser=chrome -Dheadless=true)')
    }

    options {
        ansiColor('xterm')
        timestamps()
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
            }
        }

        stage('Test') {
            steps {
                bat '''
                  if not exist mvnw.cmd (
                    echo mvnw.cmd not found & exit /b 1
                  )
                  if not "%EXTRA_ARGS%"=="" (
                    call mvnw.cmd test -Dsurefire.suiteXmlFiles=%SUITE% %EXTRA_ARGS%
                  ) else (
                    call mvnw.cmd test -Dsurefire.suiteXmlFiles=%SUITE%
                  )
                '''
            }
        }
    }

    post {
        always {
            archiveArtifacts artifacts: 'reports/**/*.*', fingerprint: true, onlyIfSuccessful: false
            junit allowEmptyResults: true, testResults: 'target/surefire-reports/*.xml'
        }
    }
}

