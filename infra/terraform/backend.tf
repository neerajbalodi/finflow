# Remote state in S3. Locking uses S3's native lockfile (no DynamoDB needed).
# Bootstrap ONCE (the bucket name must be globally unique - change it if taken):
#   aws s3api create-bucket --bucket finflow-tfstate-neerajbalodi --region ap-south-1 \
#     --create-bucket-configuration LocationConstraint=ap-south-1
terraform {
  backend "s3" {
    bucket       = "finflow-tfstate-neerajbalodi"
    key          = "finflow/terraform.tfstate"
    region       = "ap-south-1"
    use_lockfile = true
    encrypt      = true
  }
}
