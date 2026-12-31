pipeline {
    agent any
    tools { maven 'maven-3'; jdk 'jdk-17' }        // the names in your Jenkins
    parameters {
        choice(name: 'ENV', choices: ['local', 'qa'], description: 'Where to run')
        choice(name: 'GROUP', choices: ['smoke', 'regression'], description: 'What to run')
    }
    options { timeout(time: 20, unit: 'MINUTES') }
    stages {
        stage('API tests') {
            environment { API_CLIENT_SECRET = credentials('api-client-secret') }
            steps { sh 'mvn -B test -Denv=$ENV -Dgroups=$GROUP -Dthreads=4' }
        }
    }
    post {
        always {
            junit 'target/surefire-reports/TEST-*.xml'
            archiveArtifacts artifacts: 'target/allure-results/**', allowEmptyArchive: true
        }
    }
}
