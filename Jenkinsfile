pipeline{
    agent any

    stages{
        stage('Checkout scm'){
            steps{
                checkout scm
            }
        }

        stage('Verify Environment'){
            steps{
                sh 'java -version'
                sh 'mvn -version'
                sh 'docker --version'
            }
        }

        stage('Test'){
            steps{
                withCredentials([
                    string(
                        credentialsId: 'ridehub_ride_db-url',
                        variable: 'DB_URL'
                    ), usernamePassword(
                        credentialsId: 'ridehub-db',
                        usernameVariable: 'DB_USERNAME',
                        passwordVariable: 'DB_PASSWORD',
                    )
                ]){
                    sh 'mvn clean test'
                }
            }
        }

        stage('Build'){
            steps{
                sh 'mvn package -DskipTests'
            }
        }
    }
}