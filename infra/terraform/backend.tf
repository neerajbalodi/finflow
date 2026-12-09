# Remote state in S3 with a DynamoDB lock table.
# Bootstrap once (bucket name must be globally unique - edit it):
#   aws s3api create-bucket --bucket finflow-terraform-state-CHANGE-ME --region ap-south-1 \
#     --create-bucket-configuration LocationConstraint=ap-south-1
#   aws dynamodb create-table --table-name finflow-terraform-locks \
#     --attribute-definitions AttributeName=LockID,AttributeType=S \
#     --key-schema AttributeName=LockID,KeyType=HASH --billing-mode PAY_PER_REQUEST
terraform {
  backend "s3" {
    bucket         = "finflow-terraform-state-CHANGE-ME"
    key            = "finflow/terraform.tfstate"
    region         = "ap-south-1"
    dynamodb_table = "finflow-terraform-locks"
    encrypt        = true
  }
}
