
pipeline {
    agent any

    stages {

        stage('Checkout SCM') {
            steps {
                checkout scm
            }
        }

        stage('Verify Environment') {
            steps {
                sh 'java -version'
                sh 'mvn -version'
                sh 'docker --version'
            }
        }

        stage('Test') {
            steps {
                withCredentials([
                    string(
                        credentialsId: 'ridehub_ride_db-url',
                        variable: 'DB_URL'
                    ),
                    usernamePassword(
                        credentialsId: 'ridehub-db',
                        usernameVariable: 'DB_USERNAME',
                        passwordVariable: 'DB_PASSWORD'
                    )
                ]) {
                    sh 'mvn clean test'
                }
            }
        }

        stage('Build') {
            steps {
                sh 'mvn package -DskipTests'
            }
        }

        stage('Docker Build') {
            steps {
                sh 'docker build -t ridehub-ride-service:${BUILD_NUMBER} .'
            }
        }

        stage('Push to ECR') {
            steps {
                withCredentials([
                    [$class: 'AmazonWebServicesCredentialsBinding',
                     credentialsId: 'aws-ecr']
                ]) {
                    sh '''
                        set -e

                        AWS_REGION="ap-south-2"
                        AWS_ACCOUNT_ID="115628507548"
                        ECR_REPOSITORY="ridehub-ride-service"

                        ECR_REGISTRY="$AWS_ACCOUNT_ID.dkr.ecr.$AWS_REGION.amazonaws.com"

                        ECR_IMAGE="$ECR_REGISTRY/$ECR_REPOSITORY:ridehub-ride-service-$BUILD_NUMBER"

                        echo "Logging in to Amazon ECR..."

                        aws ecr get-login-password --region "$AWS_REGION" | \
                        docker login --username AWS --password-stdin "$ECR_REGISTRY"

                        echo "Tagging Docker image..."

                        docker tag \
                        "ridehub-ride-service:$BUILD_NUMBER" \
                        "$ECR_IMAGE"

                        echo "Pushing Docker image to ECR..."

                        docker push "$ECR_IMAGE"

                        echo "Successfully pushed: $ECR_IMAGE"
                    '''
                }
            }
        }

        stage('Deploy to EC2') {
            steps {
                withCredentials([
                    string(
                        credentialsId: 'ridehub_ride_db-url',
                        variable: 'DB_URL'
                    ),
                    usernamePassword(
                        credentialsId: 'ridehub-db',
                        usernameVariable: 'DB_USERNAME',
                        passwordVariable: 'DB_PASSWORD'
                    ),
                    string(
                        credentialsId: 'ridehub-jwt-secret',
                        variable: 'JWT_SECRET'
                    )
                ]) {
                    sshagent(credentials: ['ec2-ssh-key']) {
                        sh '''
                            set +x
                            set -e
                            umask 077

                            AWS_REGION="ap-south-2"
                            AWS_ACCOUNT_ID="115628507548"
                            ECR_REPOSITORY="ridehub-ride-service"

                            ECR_REGISTRY="$AWS_ACCOUNT_ID.dkr.ecr.$AWS_REGION.amazonaws.com"

                            ECR_IMAGE="$ECR_REGISTRY/$ECR_REPOSITORY:ridehub-ride-service-$BUILD_NUMBER"

                            EC2_HOST="ec2-user@ec2-18-60-58-161.ap-south-2.compute.amazonaws.com"
                            CONTAINER_NAME="ridehub-ride-service"
                            CONTAINER_PORT="8084"
                            REMOTE_ENV_FILE="/home/ec2-user/ridehub-ride-service.env"

                            echo "Writing temporary environment file..."

                            cat > deploy.env <<EOF
DB_URL=${DB_URL}
DB_USERNAME=${DB_USERNAME}
DB_PASSWORD=${DB_PASSWORD}
JWT_SECRET=${JWT_SECRET}
EOF

                            echo "Copying environment file to EC2..."

                            scp -o StrictHostKeyChecking=no \
                                deploy.env "$EC2_HOST:$REMOTE_ENV_FILE"

                            rm -f deploy.env

                            echo "Deploying on EC2..."

                            ssh -o StrictHostKeyChecking=no "$EC2_HOST" bash -s <<EOF
set -e

sudo chmod 600 "$REMOTE_ENV_FILE"

echo "Logging in to ECR..."

aws ecr get-login-password --region "$AWS_REGION" | \
sudo docker login --username AWS --password-stdin "$ECR_REGISTRY"

echo "Pulling new image..."

sudo docker pull "$ECR_IMAGE"

echo "Stopping old container..."

sudo docker stop "$CONTAINER_NAME" || true
sudo docker rm "$CONTAINER_NAME" || true

echo "Starting new container..."

sudo docker run -d \
    --name "$CONTAINER_NAME" \
    --restart unless-stopped \
    -p "$CONTAINER_PORT:$CONTAINER_PORT" \
    --env-file "$REMOTE_ENV_FILE" \
    "$ECR_IMAGE"

sleep 10

if [ "\$(sudo docker inspect -f '{{.State.Running}}' "$CONTAINER_NAME")" != "true" ]; then
    echo "Container failed to start."
    sudo docker logs --tail 100 "$CONTAINER_NAME"
    exit 1
fi

sudo rm -f "$REMOTE_ENV_FILE"

echo "Ride Service deployed successfully!"

sudo docker ps --filter "name=$CONTAINER_NAME"
EOF

                            echo "Deployment complete."
                        '''
                    }
                }
            }
        }
    }

    post {
        success {
            echo 'Tests, build, push, and deploy completed successfully!'
        }

        failure {
            echo 'Pipeline failed. Check the Jenkins console output.'
        }
    }
}
